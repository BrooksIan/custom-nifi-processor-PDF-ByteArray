package org.example;

import org.apache.nifi.util.MockFlowFile;
import org.apache.nifi.util.TestRunner;
import org.apache.nifi.util.TestRunners;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.*;

public class ByteArrayToPDFProcessorTest {

    private TestRunner testRunner;

    @BeforeEach
    public void init() {
        testRunner = TestRunners.newTestRunner(ByteArrayToPDFProcessor.class);
    }

    @Test
    public void testProcessorWithValidPDF() throws IOException {
        // Create a minimal valid PDF for testing
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        
        testRunner.enqueue(pdfBytes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify the content is preserved
        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(pdfBytes, resultBytes);
        
        // Verify metadata attributes are added
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertTrue(result.getAttribute("pdf.page.count") != null);
        assertEquals("true", result.getAttribute("pdf.valid"));
        
        // Verify filename has .pdf extension
        String filename = result.getAttribute("filename");
        assertNotNull(filename);
        assertTrue(filename.toLowerCase().endsWith(".pdf"));
    }

    @Test
    public void testProcessorWithInvalidPDF() {
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        
        // Enqueue invalid PDF content
        byte[] invalidPdf = "This is not a PDF".getBytes();
        testRunner.enqueue(invalidPdf);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.FAILURE, 1);
    }

    @Test
    public void testProcessorWithCustomFilename() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.PDF_FILENAME, "custom-output");
        
        testRunner.enqueue(pdfBytes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify custom filename with .pdf extension
        assertEquals("custom-output.pdf", result.getAttribute("filename"));
    }

    @Test
    public void testProcessorWithoutValidation() {
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "false");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        
        // Enqueue any content (not a valid PDF)
        byte[] content = "This is not a PDF".getBytes();
        testRunner.enqueue(content);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify content is preserved
        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(content, resultBytes);
        
        // Verify size metadata is added
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertEquals("unknown", result.getAttribute("pdf.valid"));
        
        // Verify filename has .pdf extension
        String filename = result.getAttribute("filename");
        assertNotNull(filename);
        assertTrue(filename.toLowerCase().endsWith(".pdf"));
    }

    @Test
    public void testProcessorWithoutMetadata() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "false");
        
        testRunner.enqueue(pdfBytes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify no metadata attributes are added
        assertNull(result.getAttribute("pdf.bytearray.size"));
        assertNull(result.getAttribute("pdf.page.count"));
        assertNull(result.getAttribute("pdf.valid"));
        
        // But filename should still be set
        assertNotNull(result.getAttribute("filename"));
    }

    @Test
    public void testProcessorWithExistingFilename() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        
        java.util.Map<String, String> attributes = new java.util.HashMap<>();
        attributes.put("filename", "existing-file");
        testRunner.enqueue(pdfBytes, attributes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify existing filename is used with .pdf extension
        assertEquals("existing-file.pdf", result.getAttribute("filename"));
    }

    @Test
    public void testProcessorWithCompressedContent() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        byte[] compressedBytes = gzip(pdfBytes);

        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.CONTENT_COMPRESSED, "true");

        testRunner.enqueue(compressedBytes);
        testRunner.run();

        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);

        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(pdfBytes, resultBytes);
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertTrue(result.getAttribute("filename").toLowerCase().endsWith(".pdf"));
    }

    @Test
    public void testProcessorWithCompressedContentAuto() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        byte[] compressedBytes = gzip(pdfBytes);

        testRunner.setProperty(ByteArrayToPDFProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.ADD_METADATA, "true");
        testRunner.setProperty(ByteArrayToPDFProcessor.CONTENT_COMPRESSED, "auto");

        java.util.Map<String, String> attributes = new java.util.HashMap<>();
        attributes.put("pdf.compressed", "true");
        testRunner.enqueue(compressedBytes, attributes);
        testRunner.run();

        testRunner.assertAllFlowFilesTransferred(ByteArrayToPDFProcessor.SUCCESS, 1);
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(ByteArrayToPDFProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(pdfBytes, resultBytes);
    }

    private static byte[] gzip(byte[] input) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        try (GZIPOutputStream gzipOut = new GZIPOutputStream(baos)) {
            gzipOut.write(input);
            gzipOut.finish();
        }
        return baos.toByteArray();
    }

    /**
     * Creates a minimal valid PDF for testing purposes.
     * This is a very simple PDF structure that PDFBox can parse.
     */
    private byte[] createMinimalPDF() {
        // Minimal PDF structure
        String pdfContent = "%PDF-1.4\n" +
                "1 0 obj\n" +
                "<< /Type /Catalog /Pages 2 0 R >>\n" +
                "endobj\n" +
                "2 0 obj\n" +
                "<< /Type /Pages /Kids [3 0 R] /Count 1 >>\n" +
                "endobj\n" +
                "3 0 obj\n" +
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] /Resources << >> /Contents 4 0 R >>\n" +
                "endobj\n" +
                "4 0 obj\n" +
                "<< /Length 44 >>\n" +
                "stream\n" +
                "BT /F1 12 Tf 100 700 Td (Hello World) Tj ET\n" +
                "endstream\n" +
                "endobj\n" +
                "xref\n" +
                "0 5\n" +
                "0000000000 65535 f \n" +
                "0000000009 00000 n \n" +
                "0000000058 00000 n \n" +
                "0000000115 00000 n \n" +
                "0000000306 00000 n \n" +
                "trailer\n" +
                "<< /Size 5 /Root 1 0 R >>\n" +
                "startxref\n" +
                "398\n" +
                "%%EOF";
        
        return pdfContent.getBytes();
    }
}

