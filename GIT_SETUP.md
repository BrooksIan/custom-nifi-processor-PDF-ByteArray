# Git Repository Setup

This project has been prepared for Git version control.

## Repository Status

✅ **Git initialized**
✅ **.gitignore configured**
✅ **.gitattributes configured**
✅ **Files staged for initial commit**

## Files to Commit

The following files are staged and ready for the initial commit:

### Configuration Files
- `.gitignore` - Git ignore rules
- `.gitattributes` - Git attributes for line endings and binary files
- `pom.xml` - Maven configuration
- `docker-compose.yml` - Docker Compose configuration
- `LICENSE` - MIT License

### Documentation
- `README.md` - Project documentation

### Source Code
- `src/main/java/org/example/PDFToByteArrayProcessor.java`
- `src/main/java/org/example/ByteArrayToPDFProcessor.java`
- `src/main/java/org/example/CreateTestPDF.java`
- `src/main/resources/META-INF/services/org.apache.nifi.processor.Processor`

### Tests
- `src/test/java/org/example/PDFToByteArrayProcessorTest.java`
- `src/test/java/org/example/ByteArrayToPDFProcessorTest.java`

### Test Data & Templates
- `test-data/test-ireland-cities.pdf` - Test PDF file
- `testFlowFile.xml` - NiFi flow template
- `testFlowFileComplete.xml` - Complete NiFi flow template

## Files Ignored

The following are automatically ignored by `.gitignore`:
- `target/` - Maven build output
- `*.nar` - NAR files (build artifacts)
- `*.class` - Compiled Java classes
- `.idea/`, `.vscode/` - IDE configuration
- `.DS_Store` - macOS system files

## Next Steps

### 1. Review Staged Files
```bash
git status
```

### 2. Make Initial Commit
```bash
git commit -m "Initial commit: PDF and ByteArray conversion NiFi processors

- Add PDFToByteArrayProcessor (PDF → ByteArray)
- Add ByteArrayToPDFProcessor (ByteArray → PDF)
- Add comprehensive unit tests
- Add Docker Compose setup
- Add test data and flow templates
- Add documentation"
```

### 3. Add Remote Repository (if applicable)
```bash
git remote add origin https://github.com/yourusername/custom-nifi-processor-PDF-ByteArray.git
```

### 4. Push to Remote
```bash
git branch -M main
git push -u origin main
```

## Optional: Remove Duplicate File

There's a duplicate PDF file in the root directory:
- `test-ireland-cities.pdf` (root) - **Not staged**
- `test-data/test-ireland-cities.pdf` - **Staged**

You may want to remove the root copy:
```bash
rm test-ireland-cities.pdf
```

## Branch Naming

The default branch is `main`. If you prefer `master`, you can rename it:
```bash
git branch -M master
```

