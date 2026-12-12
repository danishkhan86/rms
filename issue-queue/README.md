Files placed here are turned into GitHub Issues automatically by
`.github/workflows/create-issues.yml`, then removed. Format:

    ---
    title: Short title
    labels: bug, urgent
    ---
    Issue body (Markdown). Images: use raw.githubusercontent.com links to docs/issue-images/.

To update an existing issue instead, add `number: 3` to the front matter
(title and body are replaced, labels are added).

To close an issue, add `number: 7`, `action: close` and optionally `reason: not planned`
(the body becomes a closing comment; title is not needed).
To reopen one, use `number: 7` and `action: reopen` (body becomes a comment).
