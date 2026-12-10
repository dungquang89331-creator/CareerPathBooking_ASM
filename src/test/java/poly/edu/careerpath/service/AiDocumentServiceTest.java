package poly.edu.careerpath.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.InvalidPasswordException;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AiDocumentServiceTest {
    private final RagService rag = mock(RagService.class);
    private final AiDocumentService service = new AiDocumentService(rag);

    private MockMultipartFile file(String name, byte[] data) {
        return new MockMultipartFile("file", name, "application/octet-stream", data);
    }

    @Test
    void stripsUtf8BomAndNormalizesVietnamese() throws Exception {
        assertEquals(1, service.ingest(file("Hướng nghiệp.txt", "\uFEFFKỹ su\u031B phần mềm".getBytes(StandardCharsets.UTF_8))));
        verify(rag).save(isNull(), startsWith("Hướng nghiệp.txt"), eq("Kỹ sư phần mềm"),
                eq("Tài liệu Admin"), startsWith("Tài liệu tải lên:"));
    }

    @Test
    void rejectsInvalidUtf8AndBinaryText() {
        assertThrows(CharacterCodingException.class, () -> service.ingest(file("legacy.txt", new byte[]{(byte)0xFF})));
        assertThrows(IllegalArgumentException.class, () -> service.ingest(file("data.txt", new byte[]{65, 0, 66})));
        verifyNoInteractions(rag);
    }

    @Test
    void rejectsEmptyLargeAndUnsupportedFiles() {
        assertThrows(IllegalArgumentException.class, () -> service.ingest(file("empty.txt", new byte[0])));
        assertThrows(IllegalArgumentException.class, () -> service.ingest(file("large.txt", new byte[5 * 1024 * 1024 + 1])));
        assertThrows(IllegalArgumentException.class, () -> service.ingest(file("exe", new byte[]{65})));
        verifyNoInteractions(rag);
    }

    @Test
    void rejectsCorruptPdfAndOfficeFiles() {
        byte[] data = "Văn bản".getBytes(StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> service.ingest(file("report.pdf", data)));
        assertThrows(Exception.class, () -> service.ingest(file("report.docx", data)));
        assertThrows(Exception.class, () -> service.ingest(file("report.xlsx", data)));
        verifyNoInteractions(rag);
    }

    @Test
    void skipsExistingChunksAndPreservesQuotedCsv() throws Exception {
        String text = "\"Tiêu đề\",\"Nội dung, có dấu phẩy\"";
        when(rag.all()).thenReturn(List.of(new RagService.Knowledge(1, "Cũ", text, "", "")));
        assertEquals(0, service.ingest(file("report.csv", text.getBytes(StandardCharsets.UTF_8))));
        verify(rag, never()).save(any(), anyString(), anyString(), anyString(), anyString());
    }

    @Test
    void extractsTextPdfAndRejectsBlankOrPasswordProtectedPdf() throws Exception {
        assertEquals(1, service.ingest(file("java.pdf", pdf(true, false))));
        verify(rag).save(isNull(), startsWith("java.pdf"), eq("Java Backend"), anyString(), anyString());
        byte[] blank = pdf(false, false);
        byte[] locked = pdf(true, true);
        assertThrows(IllegalArgumentException.class, () -> service.ingest(file("scan.pdf", blank)));
        assertThrows(InvalidPasswordException.class, () -> service.ingest(file("locked.pdf", locked)));
    }

    private byte[] pdf(boolean withText, boolean encrypted) throws IOException {
        try (var document = new PDDocument(); var out = new ByteArrayOutputStream()) {
            var page = new PDPage();
            document.addPage(page);
            if (withText) {
                try (var stream = new PDPageContentStream(document, page)) {
                    stream.beginText();
                    stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                    stream.newLineAtOffset(50, 700);
                    stream.showText("Java Backend");
                    stream.endText();
                }
            }
            if (encrypted) document.protect(new StandardProtectionPolicy("owner", "test", new AccessPermission()));
            document.save(out);
            return out.toByteArray();
        }
    }

    @Test
    void extractsDocxAndBothXlsxSheets() throws Exception {
        try (var document = new XWPFDocument(); var out = new ByteArrayOutputStream()) {
            document.createParagraph().createRun().setText("Tư vấn nghề nghiệp");
            document.write(out);
            assertEquals(1, service.ingest(file("notes.docx", out.toByteArray())));
        }
        try (var workbook = new XSSFWorkbook(); var out = new ByteArrayOutputStream()) {
            workbook.createSheet("Kỹ năng").createRow(0).createCell(0).setCellValue("Tự học");
            workbook.createSheet("Nghề nghiệp").createRow(0).createCell(0).setCellValue("Kỹ sư");
            workbook.write(out);
            assertEquals(1, service.ingest(file("notes.xlsx", out.toByteArray())));
        }
        verify(rag).save(isNull(), startsWith("notes.docx"), eq("Tư vấn nghề nghiệp"), anyString(), anyString());
        verify(rag).save(isNull(), startsWith("notes.xlsx"), matches("(?s).*Tự học.*Kỹ sư.*"), anyString(), anyString());
    }
}
