import org.jdom2.Document;
import org.jdom2.Element;
import org.jdom2.JDOMException;
import org.jdom2.Namespace;
import org.jdom2.filter.Filters;
import org.jdom2.input.SAXBuilder;
import org.jdom2.output.Format;
import org.jdom2.output.XMLOutputter;
import org.jdom2.xpath.XPathFactory;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Updates the copies of the DROID signature files that are located in tools/droid, and updates all of the project's
 * fits.xml files to reference the new files. Additionally, FITS by default uses a slightly modified binary signature
 * file, see tools/droid/README.txt for details. These modifications are automatically applied to the new file.
 * <p>
 * The signature files are downloaded from the latest release of https://github.com/nationalarchives/pronom, where
 * The National Archives now publishes them. The PRONOM SOAP web service that this script used before no longer exists.
 * <p>
 * The signature files are under source control and should be committed after updating them.
 * <p>
 * This script requires Java 17 and the dependencies defined in tool-poms/droid-sig-pom.xml to run.
 */
public class DroidSigFileUpdater {

    private static final Path ROOT = Paths.get("");
    private static final Path DROID_TEMP = ROOT.resolve("target/droid-temp");
    private static final URI LATEST_RELEASE =
            URI.create("https://api.github.com/repos/nationalarchives/pronom/releases/latest");
    private static final Pattern ASSET_URL_PATTERN = Pattern.compile(
            "\"browser_download_url\"\\s*:\\s*\"([^\"]+/(DROID_SignatureFile_V\\d+\\.xml|container-signature-\\d+\\.xml))\"");
    private static final Path TARGET_DIR = ROOT.resolve("tools/droid");
    private static final Path FITS_XML = ROOT.resolve("xml/fits.xml");
    private static final Path TEST_FITS_XML_DIR = ROOT.resolve("testfiles/properties");

    private static final Pattern SIG_FILE_PATTERN = Pattern.compile(
            "(DROID_SignatureFile_V(\\d+)(?:_Alt)?\\.xml|container-signature-(\\d+)\\.xml)");

    private static final Pattern BIN_REPLACE = Pattern.compile(
            "<droid_sigfile>.+</droid_sigfile>");
    private static final Pattern CONTAINER_REPLACE = Pattern.compile(
            "<droid_container_sigfile>.+</droid_container_sigfile>");

    /**
     * Maps FileFormat IDs to lists of IDs that the format should take priority over.
     * See tools/droid/README.txt for details
     */
    private static final Map<Integer, List<Integer>> SIG_MODS = Map.of(
            163, List.of(1893, 2418),
            1798, List.of(1983)
    );

    public static void main(String[] args) throws Exception {
        cleanDir(DROID_TEMP);
        new DroidSigFileUpdater().updateSignatureFiles();
    }

    private final XPathFactory xPathFactory;

    public DroidSigFileUpdater() {
        this.xPathFactory = XPathFactory.instance();
    }

    private void updateSignatureFiles() throws Exception {
        var client = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();

        printf("Looking up the latest PRONOM signature release at %s", LATEST_RELEASE);
        var release = client.send(
                        HttpRequest.newBuilder(LATEST_RELEASE)
                                .header("Accept", "application/vnd.github+json")
                                .build(),
                        HttpResponse.BodyHandlers.ofString())
                .body();

        URI binaryUrl = null;
        URI containerUrl = null;
        Matcher matcher = ASSET_URL_PATTERN.matcher(release);
        while (matcher.find()) {
            if (matcher.group(2).startsWith("DROID_SignatureFile_V")) {
                binaryUrl = URI.create(matcher.group(1));
            } else {
                containerUrl = URI.create(matcher.group(1));
            }
        }
        if (binaryUrl == null || containerUrl == null) {
            throw new IllegalStateException("The latest PRONOM release does not have both signature files: " + release);
        }

        printf("Downloading latest DROID signature files");
        var binarySigFile = download(client, binaryUrl);
        var containerSigFile = download(client, containerUrl);

        printf("Installing binary sig file %s", binarySigFile.getFileName());
        printf("Installing container sig file %s", containerSigFile.getFileName());

        deleteOldSigFiles();

        var destBinarySigFile = Files.copy(binarySigFile, TARGET_DIR.resolve(binarySigFile.getFileName()));
        var destContainerSigFile = Files.copy(containerSigFile, TARGET_DIR.resolve(containerSigFile.getFileName()));
        var destAltBinarySigFile = writeAltBinarySigFile(destBinarySigFile);

        updateAllFitsXml(destAltBinarySigFile.getFileName().toString(),
                destContainerSigFile.getFileName().toString());
    }

    private void updateAllFitsXml(String binaryName, String containerName) throws IOException {
        updateSigFileReferences(FITS_XML, binaryName, containerName);
        try (var files = Files.list(TEST_FITS_XML_DIR)) {
            files.filter(f -> f.getFileName().toString().endsWith(".xml"))
                    .forEach(file -> {
                        try {
                            updateSigFileReferences(file, binaryName, containerName);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        }
    }

    private void updateSigFileReferences(Path file, String binaryName, String containerName) throws IOException {
        printf("Updating signature references in %s", file);
        var contents = Files.readString(file);

        contents = BIN_REPLACE.matcher(contents)
                .replaceAll(String.format("<droid_sigfile>%s</droid_sigfile>", binaryName));
        contents = CONTAINER_REPLACE.matcher(contents)
                .replaceAll(String.format("<droid_container_sigfile>%s</droid_container_sigfile>", containerName));

        Files.writeString(file, contents, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private void deleteOldSigFiles() throws IOException {
        try (var files = Files.list(TARGET_DIR)) {
            files.filter(f -> SIG_FILE_PATTERN.matcher(f.getFileName().toString()).matches())
                    .forEach(f -> {
                        try {
                            printf("Deleting old sig file: %s", f);
                            Files.deleteIfExists(f);
                        } catch (IOException e) {
                            throw new UncheckedIOException(e);
                        }
                    });
        }
    }

    private Path download(HttpClient client, URI url) throws IOException, InterruptedException {
        var path = url.getPath();
        var file = DROID_TEMP.resolve(path.substring(path.lastIndexOf('/') + 1));
        var response = client.send(HttpRequest.newBuilder(url).build(), HttpResponse.BodyHandlers.ofFile(file));
        if (response.statusCode() != 200) {
            throw new IOException("Download of " + url + " failed with HTTP status " + response.statusCode());
        }
        return file;
    }

    private Path writeAltBinarySigFile(Path binarySigFile) throws JDOMException, IOException {
        var altBinarySigFile = binarySigFile.getParent().resolve(binarySigFile.getFileName().toString()
                .replace(".xml", "_Alt.xml"));

        var builder = new SAXBuilder();
        var document = builder.build(binarySigFile.toFile());

        SIG_MODS.forEach((id, priorities) -> {
            var element = findFormat(document, id);
            priorities.forEach(oid -> {
                addPriorityOver(element, oid);
            });
        });

        var serializer = new XMLOutputter(Format.getPrettyFormat());
        try (Writer out = Files.newBufferedWriter(altBinarySigFile)) {
            serializer.output(document, out);
        }

        return altBinarySigFile;
    }

    private Element findFormat(Document document, int id) {
        var query = "//ns:FileFormat[@ID='" + id + "']";
        var expr = xPathFactory.compile(query, Filters.element(),
                null, Namespace.getNamespace("ns", document.getRootElement().getNamespace().getURI()));
        return expr.evaluateFirst(document);
    }

    private void addPriorityOver(Element element, int id) {
        element.addContent(new Element("HasPriorityOverFileFormatID",
                element.getNamespace()).setText(String.valueOf(id)));
    }

    private static void cleanDir(Path path) throws IOException {
        if (Files.notExists(path)) {
            Files.createDirectories(path);
            return;
        }

        try (var files = Files.walk(path)) {
            files.sorted(Comparator.reverseOrder())
                    .map(Path::toFile)
                    .forEach(File::delete);
            Files.createDirectories(path);
        }
    }

    private static void printf(String format, Object... args) {
        System.out.printf(format + "%n", args);
    }

}
