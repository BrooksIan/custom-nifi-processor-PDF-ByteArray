package org.example;

import org.apache.commons.io.IOUtils;
import org.apache.nifi.annotation.behavior.InputRequirement;
import org.apache.nifi.annotation.behavior.ReadsAttribute;
import org.apache.nifi.annotation.behavior.ReadsAttributes;
import org.apache.nifi.annotation.behavior.WritesAttribute;
import org.apache.nifi.annotation.behavior.WritesAttributes;
import org.apache.nifi.annotation.documentation.CapabilityDescription;
import org.apache.nifi.annotation.documentation.Tags;
import org.apache.nifi.annotation.lifecycle.OnScheduled;
import org.apache.nifi.components.PropertyDescriptor;
import org.apache.nifi.flowfile.FlowFile;
import org.apache.nifi.processor.AbstractProcessor;
import org.apache.nifi.processor.ProcessContext;
import org.apache.nifi.processor.ProcessSession;
import org.apache.nifi.processor.ProcessorInitializationContext;
import org.apache.nifi.processor.Relationship;
import org.apache.nifi.processor.exception.ProcessException;
import org.apache.nifi.expression.ExpressionLanguageScope;
import org.apache.nifi.processor.util.StandardValidators;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.zip.GZIPInputStream;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Tags({"PDF", "ByteArray", "Convert", "Document", "Create"})
@CapabilityDescription("Converts byte array FlowFiles to PDF documents. Validates that the input byte array represents a valid PDF document " +
        "and outputs it as a PDF file. Optionally adds metadata attributes about the PDF.")
@InputRequirement(InputRequirement.Requirement.INPUT_REQUIRED)
@ReadsAttributes({
        @ReadsAttribute(attribute = "filename", description = "The filename of the output PDF file (if not set, will use FlowFile UUID)"),
        @ReadsAttribute(attribute = "pdf.compressed", description = "When 'Content is compressed' is auto, indicates if content is GZIP-compressed")
})
@WritesAttributes({
        @WritesAttribute(attribute = "pdf.bytearray.size", description = "Size of the PDF byte array in bytes"),
        @WritesAttribute(attribute = "pdf.page.count", description = "Number of pages in the PDF document"),
        @WritesAttribute(attribute = "pdf.valid", description = "Whether the PDF is valid (always true if routed to SUCCESS)"),
        @WritesAttribute(attribute = "filename", description = "The filename of the created PDF (with .pdf extension)")
})
public class ByteArrayToPDFProcessor extends AbstractProcessor {

    public static final PropertyDescriptor VALIDATE_PDF = new PropertyDescriptor.Builder()
            .name("Validate PDF")
            .displayName("Validate PDF")
            .description("If true, validates that the input byte array represents a valid PDF document. If false, processes any input as PDF.")
            .required(true)
            .defaultValue("true")
            .allowableValues("true", "false")
            .addValidator(StandardValidators.BOOLEAN_VALIDATOR)
            .build();

    public static final PropertyDescriptor ADD_METADATA = new PropertyDescriptor.Builder()
            .name("Add Metadata")
            .displayName("Add Metadata Attributes")
            .description("If true, adds metadata attributes about the PDF (page count, size, etc.) to the FlowFile.")
            .required(true)
            .defaultValue("true")
            .allowableValues("true", "false")
            .addValidator(StandardValidators.BOOLEAN_VALIDATOR)
            .build();

    public static final PropertyDescriptor PDF_FILENAME = new PropertyDescriptor.Builder()
            .name("PDF Filename")
            .displayName("PDF Filename")
            .description("The filename for the output PDF. If not specified, uses the FlowFile filename or UUID. " +
                    "The .pdf extension will be added automatically if not present.")
            .required(false)
            .addValidator(StandardValidators.NON_EMPTY_VALIDATOR)
            .expressionLanguageSupported(ExpressionLanguageScope.FLOWFILE_ATTRIBUTES)
            .build();

    public static final PropertyDescriptor CONTENT_COMPRESSED = new PropertyDescriptor.Builder()
            .name("Content is compressed")
            .displayName("Content is compressed")
            .description("If true, the FlowFile content is GZIP-compressed and will be decompressed before conversion. " +
                    "If 'auto', uses the pdf.compressed attribute from the FlowFile (set by PDFToByteArrayProcessor when compression is enabled).")
            .required(true)
            .defaultValue("false")
            .allowableValues("true", "false", "auto")
            .addValidator(StandardValidators.NON_EMPTY_VALIDATOR)
            .build();

    public static final Relationship SUCCESS = new Relationship.Builder()
            .name("SUCCESS")
            .description("FlowFiles that were successfully converted to PDF")
            .build();

    public static final Relationship FAILURE = new Relationship.Builder()
            .name("FAILURE")
            .description("FlowFiles that failed conversion due to processing errors or invalid PDF format")
            .build();

    private List<PropertyDescriptor> descriptors;
    private Set<Relationship> relationships;

    @Override
    protected void init(final ProcessorInitializationContext context) {
        final List<PropertyDescriptor> descriptors = new ArrayList<>();
        descriptors.add(VALIDATE_PDF);
        descriptors.add(ADD_METADATA);
        descriptors.add(PDF_FILENAME);
        descriptors.add(CONTENT_COMPRESSED);
        this.descriptors = Collections.unmodifiableList(descriptors);

        final Set<Relationship> relationships = new HashSet<>();
        relationships.add(SUCCESS);
        relationships.add(FAILURE);
        this.relationships = Collections.unmodifiableSet(relationships);
    }

    @Override
    public Set<Relationship> getRelationships() {
        return this.relationships;
    }

    @Override
    public final List<PropertyDescriptor> getSupportedPropertyDescriptors() {
        return descriptors;
    }

    @OnScheduled
    public void onScheduled(final ProcessContext context) {
        // No initialization needed
    }

    @Override
    public void onTrigger(final ProcessContext context, final ProcessSession session) throws ProcessException {
        FlowFile flowFile = session.get();
        if (flowFile == null) {
            return;
        }

        boolean validatePdf = context.getProperty(VALIDATE_PDF).asBoolean();
        boolean addMetadata = context.getProperty(ADD_METADATA).asBoolean();
        String pdfFilename = context.getProperty(PDF_FILENAME).evaluateAttributeExpressions(flowFile).getValue();
        String contentCompressedValue = context.getProperty(CONTENT_COMPRESSED).getValue();
        boolean decompress = "true".equalsIgnoreCase(contentCompressedValue)
                || ("auto".equalsIgnoreCase(contentCompressedValue) && "true".equals(flowFile.getAttribute("pdf.compressed")));

        try {
            // Read the FlowFile content into a byte array
            byte[] rawBytes;
            try (InputStream inputStream = session.read(flowFile)) {
                rawBytes = IOUtils.toByteArray(inputStream);
            }

            byte[] pdfBytes;
            if (decompress) {
                try (GZIPInputStream gzipIn = new GZIPInputStream(new ByteArrayInputStream(rawBytes));
                     ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                    IOUtils.copy(gzipIn, baos);
                    pdfBytes = baos.toByteArray();
                }
            } else {
                pdfBytes = rawBytes;
            }

            // Validate PDF if requested
            if (validatePdf) {
                try (PDDocument document = Loader.loadPDF(pdfBytes)) {
                    // PDF is valid, continue processing
                    getLogger().debug("PDF validation successful for FlowFile {}", flowFile);

                    // Add metadata if requested
                    if (addMetadata) {
                        int pageCount = document.getNumberOfPages();
                        flowFile = session.putAttribute(flowFile, "pdf.bytearray.size", String.valueOf(pdfBytes.length));
                        flowFile = session.putAttribute(flowFile, "pdf.page.count", String.valueOf(pageCount));
                        flowFile = session.putAttribute(flowFile, "pdf.valid", "true");
                    }
                } catch (IOException e) {
                    getLogger().error("Invalid PDF format for FlowFile {}: {}", flowFile, e.getMessage());
                    session.transfer(flowFile, FAILURE);
                    return;
                }
            } else {
                // No validation, just add size metadata if requested
                if (addMetadata) {
                    flowFile = session.putAttribute(flowFile, "pdf.bytearray.size", String.valueOf(pdfBytes.length));
                    flowFile = session.putAttribute(flowFile, "pdf.valid", "unknown");
                }
            }

            // Determine output filename
            String outputFilename;
            if (pdfFilename != null && !pdfFilename.trim().isEmpty()) {
                outputFilename = pdfFilename.trim();
            } else {
                // Use existing filename or generate one
                String existingFilename = flowFile.getAttribute("filename");
                if (existingFilename != null && !existingFilename.isEmpty()) {
                    outputFilename = existingFilename;
                } else {
                    outputFilename = flowFile.getAttribute("uuid");
                }
            }

            // Ensure .pdf extension
            if (!outputFilename.toLowerCase().endsWith(".pdf")) {
                outputFilename = outputFilename + ".pdf";
            }

            // Update filename attribute
            flowFile = session.putAttribute(flowFile, "filename", outputFilename);

            // Write the byte array back to the FlowFile
            flowFile = session.write(flowFile, outputStream -> {
                outputStream.write(pdfBytes);
            });

            session.transfer(flowFile, SUCCESS);
            getLogger().info("Successfully converted byte array to PDF for FlowFile {} (size: {} bytes, filename: {})", 
                    flowFile, pdfBytes.length, outputFilename);

        } catch (Exception e) {
            getLogger().error("Failed to process FlowFile {}: {}", flowFile, e.getMessage(), e);
            session.transfer(flowFile, FAILURE);
        }
    }
}

