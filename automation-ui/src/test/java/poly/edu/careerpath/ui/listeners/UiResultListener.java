package poly.edu.careerpath.ui.listeners;

import org.testng.*;
import poly.edu.careerpath.ui.utils.TestPaths;
import java.nio.file.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Stable Test Case IDs for transferring actual TestNG outcomes to the workbook. */
public final class UiResultListener implements ITestListener {
    private final Map<String,String> rows = new TreeMap<>();
    private synchronized void record(ITestResult result, String status) {
        String description = result.getMethod().getDescription();
        if(description==null || !description.startsWith("UI-")) return;
        String id=description.split(":",2)[0];
        String actual=status.equals("PASS")?"All Selenium assertions passed":status.equals("NOT RUN")?"Test skipped (check configuration and report)":"Assertion or WebDriver failure (see TestNG report)";
        if (result.getThrowable() != null && !status.equals("PASS")) {
            Throwable failure = result.getThrowable();
            String location = Arrays.stream(failure.getStackTrace())
                    .filter(frame -> frame.getClassName().startsWith("poly.edu.careerpath.ui."))
                    .findFirst().map(StackTraceElement::toString).orElse("see TestNG report");
            actual = failure.getClass().getSimpleName() + " at " + location + "; see TestNG report";
        }
        rows.put(id,id+"\t"+result.getMethod().getMethodName()+"\t"+status+"\t"+actual);
    }
    @Override public void onTestSuccess(ITestResult r){record(r,"PASS");}
    @Override public void onTestFailure(ITestResult r){record(r,"FAIL");}
    @Override public void onTestSkipped(ITestResult r){record(r,"NOT RUN");}
    @Override public synchronized void onFinish(ITestContext context){
        try {
            Path output=TestPaths.target().resolve("ui-results.tsv");Files.createDirectories(output.getParent());
            List<String> lines=new ArrayList<>();lines.add("ID\tMethod\tStatus\tActual");lines.addAll(rows.values());
            Files.write(output,lines,StandardCharsets.UTF_8);
        }catch(Exception e){throw new IllegalStateException("Cannot save UI result mapping",e);}
    }
}
