---
layout: page
title: Contributing
permalink: /contributing
---

<div markdown="1" class = "main">


# Contributing

This Project welcomes contributions, suggestions, and feedback. All contributions, suggestions, and feedback you submit are accepted under the [Project's license](./README-LICENSE.md). You represent that if you do not own copyright in the code that you have the authority to submit it under the the [Project's license](./README-LICENSE.md). All feedback, suggestions, or contributions are public.

All changes to the codebase will be submitted as pull requests to the repository. Pull requests will be reviewed by at least one project [Maintainer](./MAINTAINERS.md) prior to being merged to the main project branch. Only Maintainers may merge to main. If a Maintainer creates a pull request, that request must be reviewed by another Maintainer. All pull requests will be reviewed by at least the submitter and a separate Maintainer prior to being merged to main. All pull requests must be submitted by a human. 

Maintainer status is open to anyone with an interest in the long-term maintenance of FITS. Anyone interested in becoming a project Maintainer should reach out to a member of the [Steering Committee](./STEERING-COMMITTEE.md)

The Project abides by the Organization's [code of conduct](./CODE-OF-CONDUCT.md).

# Detailed Contribution Guidelines
The following guidelines have been adapted from Samvera’s [CONTRIBUTING.md](https://github.com/samvera/.github/blob/main/CONTRIBUTING.md) documentation as it appeared in September 2026. 

## Contribution Tasks
* Reporting Issues and Adding Features
* Making Changes
* Documenting Code
* Committing Changes
* Submitting Changes

## Reporting Issues and Adding Features

* Make sure you have a [GitHub account](https://github.com/signup/free)
* Submit a [Github issue for the repository](https://github.com/samvera/.github/blob/main/issues) by:
    * Clearly describing the issue
      * Provide a descriptive summary
      * Explain the expected behavior
      * Explain the actual behavior
      * Provide steps to reproduce the actual behavior
        
## Making Changes
* Fork the repository on GitHub
* Create a topic branch from where you want to base your work
  * This is usually the `main` branch
  * To quickly create a topic branch based on `main; git branch fix/main/my_contribution main`
  * Then checkout the new branch with `git checkout fix/main/my_contribution`
  * Please avoid working directly on the `main` branch
  * Please do not create a branch called `master` (See note below.)
  * You may find the [hub suite of commands](https://github.com/defunkt/hub) helpful
* Make sure you have added sufficient tests and documentation for your changes.
* Run all the tests to assure nothing else was accidentally broken.
  
NOTE: This repository follows the FITS [Community Code of Conduct](./CODE-OF-CONDUCT.md). Please do not create a branch called master for this repository or as part of your pull request; the branch will either need to be removed or renamed before it can be considered for inclusion in the code base and history of this repository.

## Documenting Code
* Documentation should seek to answer the question "why does this code exist?"
* Document private / protected methods as desired.
* If you are working in a file with no prior documentation, do try to document as you gain understanding of the code.
  * If you don't know exactly what a bit of code does, it is extra likely that it needs to be documented. Take a stab at it and ask for feedback in your pull request. You can use the 'blame' button on GitHub to identify the original developer of the code and @mention them in your comment.
  * This work greatly increases the usability of the code base and supports the on-ramping of new committers.
  * Please be patient. This project is maintained by volunteers, who may not be immediately available to respond to questions.

## Committing changes
* Make commits of logical units
* Check for unnecessary whitespace with `git diff --check` before committing
* Make sure your commit messages are [well formed](http://tbaggery.com/2008/04/19/a-note-about-git-commit-messages.html)
* Make sure you have added the necessary tests for your changes
* Run * *all* * the tests to assure nothing else was accidentally broken

## Submitting Changes
* Read the article ["Using Pull Requests"](https://help.github.com/articles/using-pull-requests) on GitHub
* Make sure your branch is up to date with its parent branch (i.e. main)
  * `git checkout main`
  * `git pull --rebase`
  * `git checkout <your-branch>`
  * `git rebase main`
  * It is a good idea to run your tests again
* If you've made more than one commit take a moment to consider whether squashing commits together would help improve their logical grouping.
  * `git rebase --interactive main` ([See Github help](https://help.github.com/articles/interactive-rebase))
  * Squashing your branch's changes into one commit is "good form" and helps the person merging your request to see everything that is going on.
* Push your changes to a topic branch in your fork of the repository.
* Submit a pull request from your fork to the project.

# Additional Resources
* [General GitHub documentation](http://help.github.com/)
* [GitHub pull request documentation](https://help.github.com/articles/about-pull-requests/)
* [Pro Git](http://git-scm.com/book) is both a free and excellent book about Git.

---
Part of MVG-0.1-beta.

Made with love by GitHub. Licensed under the [CC-BY 4.0 License](https://creativecommons.org/licenses/by/4.0/).

</div>
