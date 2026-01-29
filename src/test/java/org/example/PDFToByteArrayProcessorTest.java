package org.example;

import org.apache.nifi.util.MockFlowFile;
import org.apache.nifi.util.TestRunner;
import org.apache.nifi.util.TestRunners;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

public class PDFToByteArrayProcessorTest {

    private TestRunner testRunner;

    @BeforeEach
    public void init() {
        testRunner = TestRunners.newTestRunner(PDFToByteArrayProcessor.class);
    }

    @Test
    public void testProcessorWithValidPDF() throws IOException {
        // Create a minimal valid PDF for testing
        // This is a simple PDF structure
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "true");
        
        testRunner.enqueue(pdfBytes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(PDFToByteArrayProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify the content is preserved
        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(pdfBytes, resultBytes);
        
        // Verify metadata attributes are added
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertTrue(result.getAttribute("pdf.page.count") != null);
        assertEquals("true", result.getAttribute("pdf.valid"));
    }

    @Test
    public void testProcessorWithInvalidPDF() {
        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "true");
        
        // Enqueue invalid PDF content
        byte[] invalidPdf = "This is not a PDF".getBytes();
        testRunner.enqueue(invalidPdf);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.FAILURE, 1);
    }

    @Test
    public void testProcessorWithoutValidation() {
        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "false");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "true");
        
        // Enqueue any content (not a valid PDF)
        byte[] content = "This is not a PDF".getBytes();
        testRunner.enqueue(content);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(PDFToByteArrayProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify content is preserved
        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        assertArrayEquals(content, resultBytes);
        
        // Verify size metadata is added
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertEquals("unknown", result.getAttribute("pdf.valid"));
    }

    @Test
    public void testProcessorWithoutMetadata() throws IOException {
        byte[] pdfBytes = createMinimalPDF();
        
        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "false");
        
        testRunner.enqueue(pdfBytes);
        testRunner.run();
        
        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.SUCCESS, 1);
        
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(PDFToByteArrayProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);
        
        // Verify no metadata attributes are added
        assertNull(result.getAttribute("pdf.bytearray.size"));
        assertNull(result.getAttribute("pdf.page.count"));
        assertNull(result.getAttribute("pdf.valid"));
    }

    @Test
    public void testEmptyFlowFile() {
        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "true");
        
        testRunner.enqueue(new byte[0]);
        testRunner.run();
        
        // Empty file should fail validation
        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.FAILURE, 1);
    }

    @Test
    public void testProcessorWithCompression() throws IOException {
        byte[] pdfBytes = createMinimalPDF();

        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.COMPRESS_CONTENT, "true");

        testRunner.enqueue(pdfBytes);
        testRunner.run();

        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.SUCCESS, 1);

        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(PDFToByteArrayProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);

        byte[] resultBytes = testRunner.getContentAsByteArray(result);
        // Result should be GZIP-compressed (starts with GZIP magic 1f 8b)
        assertTrue(resultBytes.length >= 2);
        assertEquals((byte) 0x1f, resultBytes[0]);
        assertEquals((byte) 0x8b, resultBytes[1]);

        assertEquals("true", result.getAttribute("pdf.compressed"));
        assertTrue(result.getAttribute("pdf.bytearray.size") != null);
        assertTrue(result.getAttribute("pdf.original.size") != null);
        assertTrue(Integer.parseInt(result.getAttribute("pdf.original.size")) == pdfBytes.length);
        assertTrue(Integer.parseInt(result.getAttribute("pdf.bytearray.size")) <= pdfBytes.length);

        // Decompress and verify content matches original PDF
        try (GZIPInputStream gzipIn = new GZIPInputStream(new ByteArrayInputStream(resultBytes));
             ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = gzipIn.read(buf)) > 0) {
                baos.write(buf, 0, n);
            }
            assertArrayEquals(pdfBytes, baos.toByteArray());
        }
    }

    @Test
    public void testProcessorWithCompressionNoMetadata() throws IOException {
        byte[] pdfBytes = createMinimalPDF();

        testRunner.setProperty(PDFToByteArrayProcessor.VALIDATE_PDF, "true");
        testRunner.setProperty(PDFToByteArrayProcessor.ADD_METADATA, "false");
        testRunner.setProperty(PDFToByteArrayProcessor.COMPRESS_CONTENT, "true");

        testRunner.enqueue(pdfBytes);
        testRunner.run();

        testRunner.assertAllFlowFilesTransferred(PDFToByteArrayProcessor.SUCCESS, 1);
        List<MockFlowFile> successFiles = testRunner.getFlowFilesForRelationship(PDFToByteArrayProcessor.SUCCESS);
        MockFlowFile result = successFiles.get(0);

        assertEquals("true", result.getAttribute("pdf.compressed"));
        assertNull(result.getAttribute("pdf.original.size"));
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

