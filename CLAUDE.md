# CLAUDE.md

This file gives guidance to Claude Code (and other AI assistants) when working in
this repository.

> **Status: New / empty repository.** As of the last update, this repo contained no
> source code, build configuration, or tests. The sections below are a scaffold to be
> filled in as the project takes shape. **Do not treat the placeholder content as fact —
> verify against the actual codebase and update this file when real code lands.**

## Project Overview

`FilestoHtml` — based on the repository name, the intended purpose appears to be a tool
that converts files into HTML. **This has not yet been confirmed by any code.** When the
initial implementation is committed, replace this paragraph with an accurate description:
what the tool does, who it's for, and the supported input/output formats.

## Repository Structure

_To be documented once code exists._ When adding the first modules, record the layout here,
e.g.:

```
.
├── src/            # application source
├── tests/          # test suite
├── <entrypoint>    # CLI / server entry point
└── ...
```

Keep this tree current — it is the fastest orientation aid for a new contributor or agent.

## Development Workflow

_To be documented._ Fill in the real commands once tooling is chosen. Typical entries:

| Task        | Command            |
| ----------- | ------------------ |
| Install     | _e.g._ `npm install` / `pip install -e .` |
| Run         | _e.g._ `npm start` / `python -m filestohtml` |
| Test        | _e.g._ `npm test` / `pytest` |
| Lint/Format | _e.g._ `npm run lint` / `ruff check .` |
| Build       | _e.g._ `npm run build` |

**Verify each command actually works before recording it here.**

## Conventions

_To be established._ Capture decisions as they're made:

- **Language / runtime & version** — e.g. Node 20+, Python 3.12+.
- **Code style** — formatter and linter, line length, import ordering.
- **Testing** — framework, where tests live, expected coverage.
- **Commits** — message style (e.g. Conventional Commits).
- **Naming** — file, function, and module naming patterns.

## Git Workflow

- This repository was initialized empty; the first meaningful content is being added on a
  feature branch.
- Branch from the default branch for new work; do not commit directly to it unless asked.
- Write clear, descriptive commit messages.
- Open a pull request for review rather than pushing to the default branch.

## Notes for AI Assistants

- The codebase is currently a blank slate. Before documenting anything as established
  behavior, confirm it exists in the committed code.
- When you add substantial code, **update this file in the same change** so it stays
  accurate.
- Remove the "New / empty repository" status banner above once the project has real
  source code and this document reflects it.
