package org.example;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

import java.io.IOException;

/**
 * Utility class to create a test PDF file with information about cities in Ireland.
 * This can be used to test the PDFToByteArrayProcessor.
 */
public class CreateTestPDF {
    
    public static void main(String[] args) {
        try {
            String outputPath = args.length > 0 ? args[0] : "test-ireland-cities.pdf";
            createIrelandCitiesPDF(outputPath);
            System.out.println("PDF created successfully: " + outputPath);
        } catch (IOException e) {
            System.err.println("Error creating PDF: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    public static void createIrelandCitiesPDF(String filePath) throws IOException {
        PDDocument document = new PDDocument();
        PDPageContentStream contentStream = null;
        
        try {
            PDPage page = new PDPage();
            document.addPage(page);
            contentStream = new PDPageContentStream(document, page);
            
            // Set up fonts
            PDType1Font titleFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font headingFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
            PDType1Font bodyFont = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            
            float yPosition = 750;
            float margin = 50;
            float lineHeight = 20;
            float titleLineHeight = 30;
            
            // Title
            contentStream.beginText();
            contentStream.setFont(titleFont, 24);
            contentStream.newLineAtOffset(margin, yPosition);
            contentStream.showText("Cities in Ireland");
            contentStream.endText();
            
            yPosition -= titleLineHeight * 2;
            
            // Introduction
            contentStream.beginText();
            contentStream.setFont(bodyFont, 12);
            contentStream.newLineAtOffset(margin, yPosition);
            contentStream.showText("Ireland is home to many beautiful and historic cities.");
            contentStream.endText();
            
            yPosition -= lineHeight * 2;
            
            // City information
            String[][] cities = {
                {"Dublin", "Dublin is the capital and largest city of Ireland, located on the east coast at the mouth of the River Liffey. It has a population of over 1.2 million people in the Greater Dublin Area."},
                {"Cork", "Cork is Ireland's second largest city, located in the south-west. Known as the 'Rebel City', it has a rich maritime history and a population of approximately 210,000."},
                {"Limerick", "Limerick is located in the mid-west region of Ireland, on the River Shannon. It's known for its medieval architecture and has a population of around 95,000."},
                {"Galway", "Galway is a vibrant city on the west coast of Ireland, known for its arts scene and festivals. It has a population of approximately 80,000 people."},
                {"Waterford", "Waterford is Ireland's oldest city, founded by Vikings in 914 AD. Located in the south-east, it has a population of around 54,000."},
                {"Kilkenny", "Kilkenny is a medieval city in the south-east, famous for its castle and well-preserved historic buildings. It has a population of approximately 26,000."},
                {"Wexford", "Wexford is a coastal town in the south-east, known for its annual opera festival. It has a population of around 20,000."},
                {"Sligo", "Sligo is a coastal town in the north-west, known for its connection to the poet W.B. Yeats. It has a population of approximately 20,000."}
            };
            
            for (String[] city : cities) {
                // Check if we need a new page
                if (yPosition < 100) {
                    contentStream.close();
                    PDPage newPage = new PDPage();
                    document.addPage(newPage);
                    contentStream = new PDPageContentStream(document, newPage);
                    yPosition = 750;
                }
                
                // City name (heading)
                contentStream.beginText();
                contentStream.setFont(headingFont, 14);
                contentStream.newLineAtOffset(margin, yPosition);
                contentStream.showText(city[0]);
                contentStream.endText();
                
                yPosition -= lineHeight;
                
                // City description (wrapped text)
                String description = city[1];
                String[] words = description.split(" ");
                StringBuilder line = new StringBuilder();
                
                for (String word : words) {
                    String testLine = line.length() == 0 ? word : line + " " + word;
                    float textWidth = bodyFont.getStringWidth(testLine) / 1000.0f * 12;
                    
                    if (margin + textWidth > 550) {
                        // Write current line and start new line
                        if (line.length() > 0) {
                            contentStream.beginText();
                            contentStream.setFont(bodyFont, 12);
                            contentStream.newLineAtOffset(margin, yPosition);
                            contentStream.showText(line.toString());
                            contentStream.endText();
                            yPosition -= lineHeight;
                            line = new StringBuilder(word);
                            
                            // Check if we need a new page
                            if (yPosition < 100) {
                                contentStream.close();
                                PDPage newPage = new PDPage();
                                document.addPage(newPage);
                                contentStream = new PDPageContentStream(document, newPage);
                                yPosition = 750;
                            }
                        }
                    } else {
                        line.append(line.length() == 0 ? word : " " + word);
                    }
                }
                
                // Write remaining line
                if (line.length() > 0) {
                    contentStream.beginText();
                    contentStream.setFont(bodyFont, 12);
                    contentStream.newLineAtOffset(margin, yPosition);
                    contentStream.showText(line.toString());
                    contentStream.endText();
                    yPosition -= lineHeight * 2;
                }
            }
            
            if (contentStream != null) {
                contentStream.close();
            }
            
            document.save(filePath);
        } finally {
            if (contentStream != null) {
                try {
                    contentStream.close();
                } catch (IOException e) {
                    // Ignore
                }
            }
            if (document != null) {
                document.close();
            }
        }
    }
}

