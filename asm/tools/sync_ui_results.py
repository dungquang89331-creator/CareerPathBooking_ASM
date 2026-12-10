"""Update only Test Case IDs actually reported by the latest TestNG run; save a new workbook."""
import argparse,csv
from pathlib import Path
from openpyxl import load_workbook
p=argparse.ArgumentParser();p.add_argument('report',type=Path);p.add_argument('workbook',type=Path);p.add_argument('output',type=Path);a=p.parse_args()
if a.workbook.resolve()==a.output.resolve():raise SystemExit('Choose a new output file, not the input workbook.')
with a.report.open(encoding='utf-8-sig') as f: result={r['ID']:r for r in csv.DictReader(f,delimiter='\t')}
wb=load_workbook(a.workbook);ws=wb['Test Case'];updated=0
for row in ws.iter_rows(min_row=5):
 id=row[0].value
 if id in result and id.startswith('UI-'):
  r=result[id];assert r['Status'] in ('PASS','FAIL','NOT RUN');row[9].value=r['Actual'];row[10].value=r['Status'];updated+=1
wb.save(a.output);print(f'Updated {updated} reported Selenium cases; all other outcomes unchanged.')
