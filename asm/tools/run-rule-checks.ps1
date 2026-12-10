$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '../..')
New-Item -ItemType Directory -Force target/asm-rule-checks | Out-Null
javac -encoding UTF-8 -d target/asm-rule-checks src/main/java/poly/edu/careerpath/util/InputRules.java src/main/java/poly/edu/careerpath/util/SlotConflict.java src/main/java/poly/edu/careerpath/service/Combo.java src/test/java/poly/edu/careerpath/asm/RuleChecks.java
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
java -cp target/asm-rule-checks poly.edu.careerpath.asm.RuleChecks src/test/resources/asm/rules.tsv target/asm-rule-checks/results.tsv
exit $LASTEXITCODE
