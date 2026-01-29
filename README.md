# PDF and ByteArray Conversion NiFi Processors

A collection of custom Apache NiFi processors for converting between PDF documents and byte arrays. This project includes two processors:

1. **PDFToByteArrayProcessor** - Converts PDF FlowFiles to byte arrays
2. **ByteArrayToPDFProcessor** - Converts byte array FlowFiles to PDF documents

Both processors validate PDF documents using Apache PDFBox and optionally add metadata attributes about the PDF (size, page count, etc.) to the FlowFile.

## Table of Contents

- [Features](#features)
- [Processors](#processors)
  - [PDFToByteArrayProcessor](#pdftobytearrayprocessor)
  - [ByteArrayToPDFProcessor](#bytearraytopdfprocessor)
- [Installation](#installation)
- [Docker Deployment](#docker-deployment)
- [Building the Processors](#building-the-processors)
- [Testing](#testing)
- [Usage Examples](#usage-examples)
- [Development](#development)
- [License](#license)

## Features

### PDFToByteArrayProcessor
- **PDF to ByteArray Conversion**: Converts PDF FlowFiles to byte arrays
- **Optional GZIP Compression**: Optionally GZIP-compresses the byte array to reduce size (for larger PDFs)
- **PDF Validation**: Optionally validates that input is a valid PDF document using Apache PDFBox
- **Metadata Extraction**: Optionally adds metadata attributes (size, page count, validation status)
- **Error Handling**: Routes invalid PDFs to FAILURE relationship
- **Flexible Configuration**: Configurable validation, metadata, and compression options

### ByteArrayToPDFProcessor
- **ByteArray to PDF Conversion**: Converts byte array FlowFiles to PDF documents
- **Compressed Content Support**: Optionally decompresses GZIP content (use with PDFToByteArrayProcessor compression, or set "Content is compressed" to auto to use `pdf.compressed` attribute)
- **PDF Validation**: Optionally validates that input byte array represents a valid PDF document
- **Metadata Extraction**: Optionally adds metadata attributes (size, page count, validation status)
- **Automatic Filename Handling**: Automatically adds `.pdf` extension to output filename
- **Custom Filenames**: Supports custom filename via expression language
- **Error Handling**: Routes invalid PDFs to FAILURE relationship

## Processors

### PDFToByteArrayProcessor

Converts PDF FlowFiles to byte arrays.

#### Processor Properties

| Property Name | Display Name | Description | Required | Default Value |
|--------------|--------------|-------------|----------|---------------|
| Validate PDF | Validate PDF | If true, validates that the input is a valid PDF document. If false, processes any input as PDF. | Yes | true |
| Add Metadata | Add Metadata Attributes | If true, adds metadata attributes about the PDF (page count, size, etc.) to the FlowFile. | Yes | true |
| Compress Content | Compress Content | If true, GZIP-compresses the PDF bytes before writing. Use with ByteArrayToPDFProcessor "Content is compressed" for round-trip. | Yes | false |

#### Relationships

| Name | Description |
|------|-------------|
| SUCCESS | FlowFiles that were successfully converted to byte arrays |
| FAILURE | FlowFiles that failed conversion due to processing errors or invalid PDF format |

#### FlowFile Attributes

**Input Attributes:**
- `filename`: The filename of the PDF file (if present)

**Output Attributes (when Add Metadata is enabled):**
- `pdf.bytearray.size`: Size of the byte array in bytes (compressed size if compression enabled)
- `pdf.page.count`: Number of pages in the PDF document (only when validation is enabled)
- `pdf.valid`: Whether the PDF is valid (always "true" if routed to SUCCESS, "unknown" if validation is disabled)
- `pdf.compressed`: Set to "true" when compression is enabled
- `pdf.original.size`: Original PDF size in bytes (only when compression is enabled and metadata is enabled)

### ByteArrayToPDFProcessor

Converts byte array FlowFiles to PDF documents.

#### Processor Properties

| Property Name | Display Name | Description | Required | Default Value |
|--------------|--------------|-------------|----------|---------------|
| Validate PDF | Validate PDF | If true, validates that the input byte array represents a valid PDF document. If false, processes any input as PDF. | Yes | true |
| Add Metadata | Add Metadata Attributes | If true, adds metadata attributes about the PDF (page count, size, etc.) to the FlowFile. | Yes | true |
| PDF Filename | PDF Filename | The filename for the output PDF. If not specified, uses the FlowFile filename or UUID. The .pdf extension will be added automatically if not present. Supports expression language. | No | - |
| Content is compressed | Content is compressed | If true, the FlowFile content is GZIP-compressed and will be decompressed. If "auto", uses the `pdf.compressed` attribute. | Yes | false |

#### Relationships

| Name | Description |
|------|-------------|
| SUCCESS | FlowFiles that were successfully converted to PDF |
| FAILURE | FlowFiles that failed conversion due to processing errors or invalid PDF format |

#### FlowFile Attributes

**Input Attributes:**
- `filename`: The filename of the input file (if present)
- `pdf.compressed`: When "Content is compressed" is "auto", indicates if content is GZIP-compressed

**Output Attributes (when Add Metadata is enabled):**
- `pdf.bytearray.size`: Size of the PDF byte array in bytes
- `pdf.page.count`: Number of pages in the PDF document (only when validation is enabled)
- `pdf.valid`: Whether the PDF is valid (always "true" if routed to SUCCESS, "unknown" if validation is disabled)
- `filename`: The filename of the created PDF (with .pdf extension)

## Installation

### Prerequisites

- Java 11 or higher (compatible with NiFi 1.23.2)
- Maven 3.6 or higher
- Apache NiFi 1.23.2 or compatible version

### Build from Source

1. **Clone the repository:**
   ```bash
   git clone https://github.com/yourusername/pdf-to-bytearray-nifi-processor.git
   cd pdf-to-bytearray-nifi-processor
   ```

2. **Build the project:**
   ```bash
   mvn clean package
   ```

3. **Copy the NAR file:**
   - The generated NAR file will be at: `target/pdf-to-bytearray-processor-1.0.nar`
   - Copy this file to your NiFi's `lib` directory:
     ```bash
     cp target/pdf-to-bytearray-processor-1.0.nar /path/to/nifi/lib/
     ```

4. **Restart NiFi:**
   - Restart your NiFi instance to load the processors

5. **Find the processors:**
   - In NiFi, look for "PDFToByteArrayProcessor" and "ByteArrayToPDFProcessor" in the "org.example" processor group

## Docker Deployment

This project includes a complete Docker Compose setup for easy deployment and testing.

### Docker Compose Configuration

The `docker-compose.yml` file includes:

- **NiFi 1.23.2** with both processors pre-loaded
- **Persistent volumes** for NiFi data repositories
- **Health checks** to ensure NiFi starts properly
- **Port mapping** for web interface access
- **Test data** mounted for easy testing

### Environment Variables

- `NIFI_WEB_HTTP_PORT=8080` - NiFi web interface port
- `NIFI_SENSITIVE_PROPS_KEY=changeme123456789` - Encryption key for NiFi
- `NIFI_SINGLE_USER_CREDENTIALS_USERNAME=admin` - Default username
- `NIFI_SINGLE_USER_CREDENTIALS_PASSWORD=ctsBtRBKHRAx69EqUghvvgEvjnaLjFEB` - Default password

### Running with Docker

```bash
# Start NiFi with the processors
docker-compose up -d

# Check logs
docker-compose logs -f nifi

# Stop NiFi
docker-compose down
```

### Accessing NiFi

- **URL**: http://localhost:8080/nifi/
- **Username**: admin
- **Password**: ctsBtRBKHRAx69EqUghvvgEvjnaLjFEB

### Mounted Resources

- **NAR file**: `./target/pdf-to-bytearray-processor-1.0.nar` → `/opt/nifi/nifi-current/lib/`
- **Test data**: `./test-data/` → `/opt/nifi/nifi-current/test-data/` (all PDFs available for testing)
  - `test-ireland-cities.pdf` – small test PDF
  - `An_open_source_approach_to_the_design_an.pdf` – larger PDF for conversion testing
  - `MKC4.pdf` – larger PDF for conversion testing
  - `Arduino Robotics.pdf` – larger PDF for conversion testing
- **Flow templates**: `./testFlowFile.xml` → `/opt/nifi/nifi-current/templates/`

## Building the Processors

### Prerequisites

- Java 11 or higher
- Maven 3.6 or higher

### Build Instructions

1. **Build the project:**
   ```bash
   mvn clean package
   ```

2. **The NAR file will be created at:**
   ```
   target/pdf-to-bytearray-processor-1.0.nar
   ```

3. **Run tests:**
   ```bash
   mvn test
   ```

### Force rebuild and redeploy (processor not updating)

If NiFi still uses an old version of the processor after a rebuild:

1. **Force a full rebuild** (removes `target/`, rebuilds with no cache):
   ```bash
   ./force-rebuild.sh
   ```
   Or manually:
   ```bash
   rm -rf target
   mvn clean package -U
   docker compose restart
   ```

2. **In NiFi UI:** Stop any flow that uses the processor, then either remove and re-add the processor to the canvas, or refresh the processor list so NiFi loads the new NAR.

## Testing

The project includes comprehensive unit tests using JUnit 5 and NiFi Mock framework.

### Running Tests

```bash
mvn test
```

### Test Coverage

- **Valid PDF Processing**: Tests successful conversion from valid PDF
- **Invalid PDF Handling**: Tests error handling for invalid PDF content
- **Property Validation**: Tests all processor properties
- **Relationship Routing**: Tests SUCCESS and FAILURE relationship routing
- **Metadata Attributes**: Tests metadata attribute addition
- **Empty FlowFile Handling**: Tests handling of empty FlowFiles
- **Filename Handling**: Tests automatic .pdf extension addition (ByteArrayToPDFProcessor)

**Total Test Coverage**: 15 tests (7 for PDFToByteArrayProcessor + 8 for ByteArrayToPDFProcessor), including compression round-trip

## Usage Examples

### Example 1: PDF to ByteArray Conversion

**Flow:**
```
GetFile → PDFToByteArrayProcessor → LogAttribute
```

**Configuration:**
- Validate PDF: `true`
- Add Metadata: `true`

**Input:** A FlowFile containing a valid PDF document

**Output:** 
- FlowFile with the same PDF content as byte array
- Attributes added:
  - `pdf.bytearray.size`: "12345"
  - `pdf.page.count`: "5"
  - `pdf.valid`: "true"

### Example 2: ByteArray to PDF Conversion

**Flow:**
```
GetFile → ByteArrayToPDFProcessor → PutFile
```

**Configuration:**
- Validate PDF: `true`
- Add Metadata: `true`
- PDF Filename: `output-document` (optional)

**Input:** A FlowFile containing a byte array representing a PDF

**Output:**
- FlowFile with PDF content
- Filename automatically set to `output-document.pdf`
- Attributes added:
  - `pdf.bytearray.size`: "12345"
  - `pdf.page.count`: "5"
  - `pdf.valid`: "true"
  - `filename`: "output-document.pdf"

### Example 3: Round-Trip Conversion

**Flow:**
```
GetFile → PDFToByteArrayProcessor → ByteArrayToPDFProcessor → PutFile
```

This flow demonstrates converting a PDF to byte array and back to PDF, useful for validation and processing pipelines.

### Example 4: Compression for Larger PDFs

**Flow:**
```
GetFile → PDFToByteArrayProcessor → ByteArrayToPDFProcessor → PutFile
```

**Configuration:**
- **PDFToByteArrayProcessor**: Compress Content: `true`, Validate PDF: `true`, Add Metadata: `true`
- **ByteArrayToPDFProcessor**: Content is compressed: `auto` (or `true`), Validate PDF: `true`, Add Metadata: `true`

**Input:** A larger PDF document

**Output:**
- FlowFile content is GZIP-compressed between the two processors (smaller content size)
- ByteArrayToPDFProcessor decompresses using the `pdf.compressed` attribute when "Content is compressed" is `auto`
- Final PDF is identical to the original

Use compression when moving large PDFs through the flow to reduce content repository and network usage.

### Example 5: Conversion Without Validation

**Configuration:**
- Validate PDF: `false`
- Add Metadata: `true`

**Input:** Any FlowFile content

**Output:**
- FlowFile with content preserved
- Attributes added:
  - `pdf.bytearray.size`: "12345"
  - `pdf.valid`: "unknown"

## Development

### Project Structure

```
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── org/example/
│   │   │       ├── PDFToByteArrayProcessor.java
│   │   │       ├── ByteArrayToPDFProcessor.java
│   │   │       └── CreateTestPDF.java
│   │   └── resources/
│   │       └── META-INF/
│   │           └── services/
│   │               └── org.apache.nifi.processor.Processor
│   └── test/
│       └── java/
│           └── org/example/
│               ├── PDFToByteArrayProcessorTest.java
│               └── ByteArrayToPDFProcessorTest.java
├── test-data/
│   └── test-ireland-cities.pdf    # Test PDF file
├── target/
│   └── pdf-to-bytearray-processor-1.0.nar    # Built NAR file (after mvn package)
├── docker-compose.yml              # Docker setup
├── testFlowFile.xml               # NiFi flow template
└── pom.xml                        # Maven configuration
```

### Key Components

- **PDFToByteArrayProcessor**: Converts PDF FlowFiles to byte arrays
- **ByteArrayToPDFProcessor**: Converts byte array FlowFiles to PDF documents
- **PDF Validation**: Uses Apache PDFBox for robust PDF validation
- **Property Descriptors**: Define processor configuration properties
- **Relationships**: Define success and failure paths for FlowFiles

### Dependencies

The processors use the following key dependencies:

- **Apache NiFi API 1.23.2**: Core NiFi processor framework
- **PDFBox 3.0.5**: PDF validation and processing
- **Apache Commons IO 2.11.0**: I/O utilities
- **Jackson 2.15.2**: JSON processing (for potential future features)
- **JUnit 5**: Unit testing framework
- **NiFi Mock 1.23.2**: NiFi testing utilities

## How It Works

### PDFToByteArrayProcessor

1. **Input**: The processor receives a FlowFile containing PDF content
2. **Reading**: The FlowFile content is read into a byte array
3. **Validation** (optional): If enabled, the processor validates the content is a valid PDF using PDFBox
4. **Metadata Extraction** (optional): If enabled, extracts metadata like page count and adds it as FlowFile attributes
5. **Output**: The byte array is written back to the FlowFile and routed to SUCCESS relationship

### ByteArrayToPDFProcessor

1. **Input**: The processor receives a FlowFile containing byte array content
2. **Reading**: The FlowFile content is read into a byte array
3. **Validation** (optional): If enabled, the processor validates the content is a valid PDF using PDFBox
4. **Metadata Extraction** (optional): If enabled, extracts metadata like page count and adds it as FlowFile attributes
5. **Filename Handling**: Sets or updates the filename attribute with `.pdf` extension
6. **Output**: The byte array is written back to the FlowFile and routed to SUCCESS relationship

## Error Handling

- **Invalid PDF**: If validation is enabled and the content is not a valid PDF, the FlowFile is routed to FAILURE
- **Processing Errors**: Any exceptions during processing result in the FlowFile being routed to FAILURE
- **Empty FlowFiles**: Empty FlowFiles fail validation and are routed to FAILURE

## Contributing

We welcome contributions! Please follow these steps:

1. **Fork the repository**
2. **Create a feature branch:**
   ```bash
   git checkout -b feature/your-feature-name
   ```
3. **Make your changes** and add tests
4. **Run the test suite:**
   ```bash
   mvn test
   ```
5. **Commit your changes:**
   ```bash
   git commit -m "Add your feature description"
   ```
6. **Push to your branch:**
   ```bash
   git push origin feature/your-feature-name
   ```
7. **Create a Pull Request**

### Development Guidelines

- Follow Java coding standards
- Add unit tests for new functionality
- Update documentation as needed
- Ensure all tests pass before submitting PR

## License

This project is licensed under the MIT License - see the LICENSE file for details.

## Support

- **Issues**: Report bugs and request features via GitHub Issues
- **Documentation**: Check this README for usage information

## Acknowledgments

- Apache NiFi - Data flow processing framework
- Apache PDFBox - PDF processing library
- Apache Commons IO - I/O utilities

## Related Projects

This processor is inspired by and follows similar patterns to:
- [custom-nifi-processor-pdfbox](https://github.com/BrooksIan/custom-nifi-processor-pdfbox) - JSON to PDF conversion processor
