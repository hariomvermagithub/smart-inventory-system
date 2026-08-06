package com.stockflowai.modules.billing.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.stockflowai.modules.billing.entity.InvoiceItem;
import com.stockflowai.modules.billing.entity.Sale;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@Slf4j
public class PdfGenerationService {

    @Value("${stockflow.app.company-name}")
    private String companyName;

    @Value("${stockflow.app.company-address}")
    private String companyAddress;

    @Value("${stockflow.app.company-gstin}")
    private String companyGstin;

    public String generateInvoicePdf(Sale sale, List<InvoiceItem> items) throws IOException {
        String directoryPath = "invoices";
        File directory = new File(directoryPath);
        if (!directory.exists()) {
            boolean created = directory.mkdirs();
            if (created) log.info("Created invoices directory: {}", directory.getAbsolutePath());
        }

        String fileName = sale.getInvoiceNumber() + ".pdf";
        File file = new File(directory, fileName);
        String absolutePath = file.getAbsolutePath();

        Document document = new Document(PageSize.A4, 36, 36, 36, 36);
        try (FileOutputStream fos = new FileOutputStream(file)) {
            PdfWriter.getInstance(document, fos);
            document.open();

            // Font Styles
            Font companyFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Font.BOLD);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, Font.BOLD);
            Font normalFont = FontFactory.getFont(FontFactory.HELVETICA, 10);
            Font boldFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, Font.BOLD);

            // Header Section
            Paragraph companyNamePara = new Paragraph(companyName, companyFont);
            companyNamePara.setAlignment(Element.ALIGN_LEFT);
            document.add(companyNamePara);

            Paragraph detailsPara = new Paragraph(
                    companyAddress + "\nGSTIN: " + companyGstin + "\n",
                    normalFont
            );
            detailsPara.setAlignment(Element.ALIGN_LEFT);
            document.add(detailsPara);

            document.add(new Paragraph("\n"));

            // Invoice Info Table
            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            
            PdfPCell cell1 = new PdfPCell(new Paragraph("Invoice Number: " + sale.getInvoiceNumber(), boldFont));
            cell1.setBorder(Rectangle.NO_BORDER);
            infoTable.addCell(cell1);

            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
            PdfPCell cell2 = new PdfPCell(new Paragraph("Date: " + sale.getCreatedAt().format(formatter), boldFont));
            cell2.setBorder(Rectangle.NO_BORDER);
            cell2.setHorizontalAlignment(Element.ALIGN_RIGHT);
            infoTable.addCell(cell2);

            document.add(infoTable);
            document.add(new Paragraph("\n"));

            // Items Table
            PdfPTable table = new PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{3f, 1f, 1.5f, 1f, 1.5f, 2f});

            // Table Headers
            String[] headers = {"Item SKU & Name", "Qty", "Unit Price", "GST %", "GST Amt", "Total"};
            for (String header : headers) {
                PdfPCell headerCell = new PdfPCell(new Paragraph(header, boldFont));
                headerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                headerCell.setPadding(5);
                table.addCell(headerCell);
            }

            // Populating table cells
            for (InvoiceItem item : items) {
                table.addCell(new PdfPCell(new Paragraph(item.getProduct().getName() + " (" + item.getProduct().getSku() + ")", normalFont)));
                
                PdfPCell qtyCell = new PdfPCell(new Paragraph(String.valueOf(item.getQuantity()), normalFont));
                qtyCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(qtyCell);

                table.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", item.getUnitPrice()), normalFont)));
                
                PdfPCell gstPctCell = new PdfPCell(new Paragraph(item.getGstPercentage() + "%", normalFont));
                gstPctCell.setHorizontalAlignment(Element.ALIGN_CENTER);
                table.addCell(gstPctCell);

                table.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", item.getGstAmount()), normalFont)));
                table.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", item.getTotalAmount()), normalFont)));
            }

            document.add(table);
            document.add(new Paragraph("\n"));

            // Summary Totals Table
            PdfPTable summaryTable = new PdfPTable(2);
            summaryTable.setWidthPercentage(40);
            summaryTable.setHorizontalAlignment(Element.ALIGN_RIGHT);

            summaryTable.addCell(new PdfPCell(new Paragraph("Discount:", boldFont)));
            summaryTable.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", sale.getDiscount()), normalFont)));

            summaryTable.addCell(new PdfPCell(new Paragraph("GST Tax Total:", boldFont)));
            summaryTable.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", sale.getGstAmount()), normalFont)));

            summaryTable.addCell(new PdfPCell(new Paragraph("Grand Total:", companyFont)));
            summaryTable.addCell(new PdfPCell(new Paragraph("$" + String.format("%.2f", sale.getTotalAmount()), companyFont)));

            document.add(summaryTable);
            document.add(new Paragraph("\n"));

            // Footer / Payment method
            Paragraph paymentPara = new Paragraph("Paid via: " + sale.getPaymentMethod().name(), boldFont);
            document.add(paymentPara);

            Paragraph footerPara = new Paragraph("\nThank you for shopping with us! Please scan the product QR code for return audits.", normalFont);
            footerPara.setAlignment(Element.ALIGN_CENTER);
            document.add(footerPara);

            document.close();
        } catch (DocumentException e) {
            log.error("Failed to compile invoice PDF details", e);
            throw new IOException("PDF generation failed: " + e.getMessage());
        }

        return absolutePath;
    }
}
