#!/usr/bin/env python3
"""Convert business plan markdown to styled HTML, then to PDF via Edge."""

import markdown
import subprocess
import os
import re

# Read the markdown
with open("docs/business-plan/business-plan.md", "r", encoding="utf-8") as f:
    md_content = f.read()

# Split cover section from body (everything before "## 第一章" is cover)
parts = md_content.split("## 第一章", 1)
cover_md = parts[0]
body_md = "## 第一章" + parts[1] if len(parts) > 1 else ""

# Professional CSS with brand colors
css = r"""
<style>
  @page {
    size: A4;
    margin: 2cm 2.2cm;
    @bottom-center {
      content: "— " counter(page) " —";
      font-family: "Microsoft YaHei", "PingFang SC", sans-serif;
      font-size: 9pt;
      color: #9b8b6f;
    }
  }
  @page:first {
    @bottom-center { content: none; }
  }

  * { box-sizing: border-box; margin: 0; padding: 0; }

  body {
    font-family: "Microsoft YaHei", "PingFang SC", -apple-system, sans-serif;
    font-size: 11pt;
    line-height: 1.8;
    color: #3d3226;
    max-width: 100%;
  }

  /* ===== COVER PAGE ===== */
  .cover {
    page-break-after: always;
    text-align: center;
    padding: 100px 60px 80px;
    background: linear-gradient(180deg, #fef9ed 0%, #f6f3ea 35%, #ffffff 100%);
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    justify-content: center;
  }
  .cover .logo {
    width: 100px;
    height: 100px;
    margin: 0 auto 36px;
    border-radius: 50%;
    background: linear-gradient(135deg, #d4a843 0%, #e8684a 100%);
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 42px;
    color: #fff;
    box-shadow: 0 6px 28px rgba(212,168,67,0.35);
  }
  .cover h1 {
    font-size: 26pt;
    color: #3d3226;
    margin: 0 0 10px;
    letter-spacing: 2px;
    font-weight: 700;
    border: none;
    padding: 0;
    page-break-before: auto;
  }
  .cover .tagline {
    font-size: 13pt;
    color: #d4a843;
    margin-bottom: 40px;
    letter-spacing: 4px;
    font-weight: 500;
  }
  .cover .divider {
    width: 80px;
    height: 3px;
    background: #d4a843;
    margin: 0 auto 40px;
  }
  .cover .info-table {
    margin: 0 auto;
    text-align: left;
    font-size: 11pt;
    color: #5a4636;
    line-height: 2.4;
  }
  .cover .info-table .label {
    display: inline-block;
    width: 100px;
    color: #3d3226;
    font-weight: 600;
    text-align: right;
    margin-right: 12px;
  }

  /* ===== HEADINGS ===== */
  h1 {
    font-size: 20pt;
    color: #3d3226;
    margin: 36px 0 18px;
    padding-bottom: 10px;
    border-bottom: 2.5px solid #d4a843;
    page-break-before: always;
    page-break-after: avoid;
  }
  h1.chapter-one { page-break-before: avoid; }

  h2 {
    font-size: 15pt;
    color: #5a4636;
    margin: 26px 0 12px;
    page-break-after: avoid;
  }

  h3 {
    font-size: 12.5pt;
    color: #3d3226;
    margin: 20px 0 10px;
    page-break-after: avoid;
  }

  h4 {
    font-size: 11pt;
    color: #5a4636;
    margin: 14px 0 8px;
    page-break-after: avoid;
  }

  /* ===== PARAGRAPHS & LISTS ===== */
  p { margin: 8px 0; text-align: justify; }
  ul, ol { margin: 8px 0 8px 20px; }
  li { margin: 4px 0; }

  /* ===== TABLES ===== */
  table {
    width: 100%;
    border-collapse: collapse;
    margin: 16px 0;
    font-size: 10pt;
    page-break-inside: avoid;
  }
  thead th {
    background: #d4a843;
    color: #fff;
    padding: 9px 10px;
    text-align: center;
    font-weight: 600;
    font-size: 10pt;
  }
  tbody td {
    padding: 7px 10px;
    border-bottom: 1px solid #ece4d0;
    text-align: center;
  }
  tbody td:first-child { text-align: left; }
  tbody tr:nth-child(even) { background: #fef9ed; }

  /* ===== BLOCKQUOTE ===== */
  blockquote {
    margin: 14px 0;
    padding: 14px 18px;
    background: #fef9ed;
    border-left: 4px solid #d4a843;
    font-size: 10.5pt;
    color: #5a4636;
    page-break-inside: avoid;
  }
  blockquote p { margin: 0; }

  /* ===== CODE / PRE ===== */
  pre {
    background: #faf8f0;
    border: 1px solid #ece4d0;
    border-radius: 6px;
    padding: 12px 16px;
    font-size: 8.5pt;
    line-height: 1.5;
    overflow-x: auto;
    page-break-inside: avoid;
    font-family: "Courier New", Consolas, monospace;
    white-space: pre-wrap;
  }
  code {
    background: #faf8f0;
    padding: 2px 6px;
    border-radius: 3px;
    font-size: 9.5pt;
  }
  pre code { background: none; padding: 0; }

  /* ===== HR ===== */
  hr {
    border: none;
    border-top: 1px solid #ece4d0;
    margin: 28px 0;
  }

  /* ===== STRONG / EM ===== */
  strong { color: #3d3226; }

  /* ===== BACK COVER ===== */
  .back-cover {
    page-break-before: always;
    text-align: center;
    padding: 100px 40px;
    background: linear-gradient(0deg, #fef9ed 0%, #f6f3ea 35%, #ffffff 100%);
    min-height: 100vh;
    display: flex;
    flex-direction: column;
    justify-content: center;
  }
  .back-cover h2 {
    font-size: 22pt;
    color: #3d3226;
    margin-bottom: 14px;
    border: none;
  }
  .back-cover .slogan {
    font-size: 16pt;
    color: #d4a843;
    margin: 30px 0;
    letter-spacing: 3px;
  }
  .back-cover .contact {
    margin-top: 36px;
    font-size: 11pt;
    color: #5a4636;
    line-height: 2.2;
  }

  /* ===== PRINT ===== */
  @media print {
    body { font-size: 10.5pt; }
    h1 { font-size: 18pt; }
    h2 { font-size: 13pt; }
  }
</style>
"""

# Build the cover page manually in HTML
cover_html = r"""
<div class="cover">
  <div class="logo">&#127818;</div>
  <h1>客家金柚AI智荐系统</h1>
  <p class="tagline">AI赋能金柚产业&ensp;·&ensp;科技助力乡村振兴</p>
  <div class="divider"></div>
  <div class="info-table">
    <div><span class="label">项目名称</span>客家金柚特色农产品AI智荐系统</div>
    <div><span class="label">参赛赛道</span>青年红色筑梦之旅</div>
    <div><span class="label">参赛组别</span>创意组</div>
    <div><span class="label">团队名称</span>[待填写]</div>
    <div><span class="label">项目负责人</span>[待填写]</div>
    <div><span class="label">指导教师</span>[待填写]</div>
    <div><span class="label">所属学院</span>[待填写]</div>
    <div><span class="label">提交日期</span>2026年6月</div>
  </div>
</div>
"""

# Convert body markdown to HTML
body_html = markdown.markdown(
    body_md,
    extensions=['tables', 'fenced_code', 'toc', 'nl2br']
)

# Make the first h1 not page-break
body_html = body_html.replace('<h1>第一章', '<h1 class="chapter-one">第一章', 1)

# Wrap back cover in styled div
body_html = body_html.replace('<div style="text-align: center;">', '<div class="back-cover">')

# Build complete HTML
html = f"""<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<title>客家金柚AI智荐系统 — 商业计划书</title>
{css}
</head>
<body>
{cover_html}
{body_html}
</body>
</html>
"""

# Write HTML
output_path = "docs/business-plan/business-plan.html"
with open(output_path, "w", encoding="utf-8") as f:
    f.write(html)
print(f"HTML written: {output_path} ({len(html)} bytes)")

# Convert to PDF via Edge headless
pdf_path = os.path.abspath("docs/business-plan/business-plan.pdf")
html_abs = os.path.abspath(output_path)

edge = r"C:\Program Files (x86)\Microsoft\Edge\Application\msedge.exe"
if not os.path.exists(edge):
    edge = r"C:\Program Files\Microsoft\Edge\Application\msedge.exe"

result = subprocess.run(
    [edge, "--headless", "--disable-gpu", "--no-sandbox",
     f"--print-to-pdf={pdf_path}", "--print-to-pdf-no-header",
     f"file:///{html_abs.replace(os.sep, '/')}"],
    capture_output=True, text=True, timeout=60
)

if os.path.exists(pdf_path):
    size_mb = os.path.getsize(pdf_path) / (1024 * 1024)
    print(f"PDF created: {pdf_path} ({size_mb:.1f} MB)")
else:
    print("PDF creation failed. Opening HTML in browser...")
    subprocess.run(["start", html_abs], shell=True)
