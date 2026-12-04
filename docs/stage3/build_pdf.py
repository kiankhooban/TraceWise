#!/usr/bin/env python3
"""Builds stage3-report.pdf from stage3-report.md with headless Google Chrome (as docs/stage2/build_pdf.py does).

Requires the `markdown` package. Usage: python3 build_pdf.py
"""
import pathlib
import re
import subprocess

import markdown

HERE = pathlib.Path(__file__).resolve().parent
CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
CSS = """@page { size: A4; margin: 14mm; }
body{font-family:-apple-system,Helvetica,Arial;font-size:10pt;line-height:1.35}
h1{page-break-before:always;font-size:18pt} h1:first-of-type{page-break-before:avoid}
h2{font-size:14pt;margin-top:18pt} h3{font-size:12pt;page-break-after:avoid}
table{border-collapse:collapse;width:100%;font-size:8.5pt;margin:6pt 0}
td,th{border:1px solid #999;padding:3px 5px;vertical-align:top}
blockquote{margin:6pt 0 6pt 8pt;padding-left:8pt;border-left:1px solid #999;color:#222}
pre{background:#f4f4f4;padding:6px;font-size:8pt;white-space:pre-wrap}
code{font-size:8.5pt;overflow-wrap:anywhere}"""


def main():
    md = (HERE / "stage3-report.md").read_text()
    body = markdown.markdown(md, extensions=["tables", "toc", "sane_lists", "fenced_code"], tab_length=2)
    body = re.sub(r'<hr />\s*(?=<h1)', '', body)  # h1 already starts a new page
    out_html = HERE / ".report-build.html"
    out_html.write_text(f"<html><head><meta charset='utf-8'><style>{CSS}</style></head><body>{body}</body></html>")
    subprocess.run([CHROME, "--headless", "--no-pdf-header-footer", "--allow-file-access-from-files",
                    f"--print-to-pdf={HERE / 'stage3-report.pdf'}", out_html.as_uri()],
                   check=True, capture_output=True)
    out_html.unlink()
    print("wrote", HERE / "stage3-report.pdf")


if __name__ == "__main__":
    main()
