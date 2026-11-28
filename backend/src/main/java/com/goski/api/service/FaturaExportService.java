package com.goski.api.service;

import com.goski.api.entity.Abone;
import com.goski.api.entity.Fatura;
import com.goski.api.entity.Kullanici;
import com.goski.api.entity.Odeme;
import com.goski.api.entity.Sayac;
import com.goski.api.entity.Tarife;
import com.goski.api.entity.TarifeKademe;
import com.goski.api.entity.enums.FaturaDurum;
import com.goski.api.entity.enums.Rol;
import com.goski.api.exception.ResourceNotFoundException;
import com.goski.api.repository.FaturaRepository;
import com.goski.api.repository.KullaniciRepository;
import com.goski.api.repository.OdemeRepository;
import com.goski.api.repository.TarifeKademeRepository;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FaturaExportService {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static final String REGULAR_FONT_PATH = "liberation/LiberationSans-Regular.ttf";
    private static final String BOLD_FONT_PATH = "liberation/LiberationSans-Bold.ttf";
    private static final Color BRAND_COLOR = new Color(45, 49, 57);
    private static final Color LIGHT_COLOR = new Color(250, 249, 245);

    private final FaturaRepository faturaRepository;
    private final KullaniciRepository kullaniciRepository;
    private final TarifeKademeRepository tarifeKademeRepository;
    private final OdemeRepository odemeRepository;

    @Transactional(readOnly = true)
    public byte[] faturaPdfOlustur(Long faturaId, String email) {
        Kullanici kullanici = findKullanici(email);
        Fatura fatura = faturaRepository.findById(faturaId)
                .orElseThrow(() -> new ResourceNotFoundException("Fatura bulunamadı."));
        if (!isPersonel(kullanici)
                && !fatura.getAbone().getKullanici().getId().equals(kullanici.getId())) {
            throw new AccessDeniedException("Bu faturaya erişim yetkiniz yok.");
        }

        Abone abone = fatura.getAbone();
        Sayac sayac = fatura.getSayac();
        Tarife tarife = fatura.getTarife();
        List<TarifeKademe> kademeler = tarifeKademeRepository
                .findByTarifeIdOrderByAltLimitM3Asc(tarife.getId());
        List<Odeme> odemeler = odemeRepository
                .findByFaturaIdOrderByOdemeZamaniDesc(faturaId);

        try {
            return createPdf(fatura, abone, sayac, tarife, kademeler, odemeler);
        } catch (DocumentException | IOException exception) {
            throw new IllegalStateException("Fatura PDF'i oluşturulamadı.", exception);
        }
    }

    @Transactional(readOnly = true)
    public byte[] faturalarExcelOlustur(String email, FaturaDurum durum) {
        Kullanici kullanici = findKullanici(email);
        List<Fatura> faturalar;
        if (isPersonel(kullanici)) {
            faturalar = durum == null
                    ? faturaRepository.findAll()
                    : faturaRepository.findByDurumOrderByDonemBitisDesc(durum);
        } else {
            faturalar = durum == null
                    ? faturaRepository.findByAboneKullaniciIdOrderByDonemBitisDesc(kullanici.getId())
                    : faturaRepository.findByAboneKullaniciIdAndDurumOrderByDonemBitisDesc(
                            kullanici.getId(),
                            durum
                    );
        }

        try (XSSFWorkbook workbook = new XSSFWorkbook();
                ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Faturalar");
            CellStyle headerStyle = createExcelHeaderStyle(workbook);
            CellStyle decimalStyle = workbook.createCellStyle();
            CellStyle currencyStyle = workbook.createCellStyle();
            DataFormat dataFormat = workbook.createDataFormat();
            decimalStyle.setDataFormat(dataFormat.getFormat("#,##0.000"));
            currencyStyle.setDataFormat(dataFormat.getFormat("#,##0.00"));

            String[] headers = {
                "Fatura No", "Abone No", "Ad Soyad", "Sayaç Seri No", "Tarife",
                "Dönem Başlangıç", "Dönem Bitiş", "Tüketim (m³)", "Tutar (TL)",
                "Son Ödeme Tarihi", "Durum", "Ödeme Referans No"
            };
            Row header = sheet.createRow(0);
            for (int column = 0; column < headers.length; column++) {
                Cell cell = header.createCell(column);
                cell.setCellValue(headers[column]);
                cell.setCellStyle(headerStyle);
            }

            int rowNumber = 1;
            for (Fatura fatura : faturalar) {
                Row row = sheet.createRow(rowNumber++);
                Abone abone = fatura.getAbone();
                row.createCell(0).setCellValue(fatura.getId());
                row.createCell(1).setCellValue(abone.getAboneNo());
                row.createCell(2).setCellValue(abone.getAdSoyad());
                row.createCell(3).setCellValue(fatura.getSayac().getSeriNo());
                row.createCell(4).setCellValue(fatura.getTarife().getAd());
                row.createCell(5).setCellValue(fatura.getDonemBaslangic().format(DATE_FORMAT));
                row.createCell(6).setCellValue(fatura.getDonemBitis().format(DATE_FORMAT));
                Cell consumptionCell = row.createCell(7);
                consumptionCell.setCellValue(fatura.getTuketimM3().doubleValue());
                consumptionCell.setCellStyle(decimalStyle);
                Cell amountCell = row.createCell(8);
                amountCell.setCellValue(fatura.getTutar().doubleValue());
                amountCell.setCellStyle(currencyStyle);
                row.createCell(9).setCellValue(fatura.getSonOdemeTarihi().format(DATE_FORMAT));
                row.createCell(10).setCellValue(fatura.getDurum().name());
                row.createCell(11).setCellValue(latestPaymentReference(fatura.getId()));
            }

            Row totalRow = sheet.createRow(rowNumber);
            totalRow.createCell(6).setCellValue("GENEL TOPLAM");
            Cell totalConsumption = totalRow.createCell(7);
            totalConsumption.setCellFormula("SUM(H2:H" + rowNumber + ")");
            totalConsumption.setCellStyle(decimalStyle);
            Cell totalAmount = totalRow.createCell(8);
            totalAmount.setCellFormula("SUM(I2:I" + rowNumber + ")");
            totalAmount.setCellStyle(currencyStyle);
            for (int column = 0; column < headers.length; column++) {
                sheet.autoSizeColumn(column);
            }

            workbook.write(output);
            return output.toByteArray();
        } catch (IOException exception) {
            throw new IllegalStateException("Faturalar Excel dosyası oluşturulamadı.", exception);
        }
    }

    private byte[] createPdf(
            Fatura fatura,
            Abone abone,
            Sayac sayac,
            Tarife tarife,
            List<TarifeKademe> kademeler,
            List<Odeme> odemeler
    ) throws DocumentException, IOException {
        BaseFont regularBaseFont = BaseFont.createFont(
                REGULAR_FONT_PATH,
                BaseFont.IDENTITY_H,
                BaseFont.EMBEDDED
        );
        BaseFont boldBaseFont = BaseFont.createFont(
                BOLD_FONT_PATH,
                BaseFont.IDENTITY_H,
                BaseFont.EMBEDDED
        );
        Font regular = new Font(regularBaseFont, 9, Font.NORMAL, BRAND_COLOR);
        Font small = new Font(regularBaseFont, 8, Font.NORMAL, BRAND_COLOR);
        Font bold = new Font(boldBaseFont, 9, Font.BOLD, BRAND_COLOR);
        Font title = new Font(boldBaseFont, 17, Font.BOLD, BRAND_COLOR);
        Font subtitle = new Font(boldBaseFont, 12, Font.BOLD, BRAND_COLOR);

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 42, 42, 38, 38);
            PdfWriter.getInstance(document, output);
            document.open();

            Paragraph brand = new Paragraph("GoSKİ — Akıllı Su Sayacı ve Abone Hizmetleri", bold);
            brand.setAlignment(Element.ALIGN_CENTER);
            document.add(brand);
            Paragraph heading = new Paragraph("SU FATURASI / ÖDEME BELGESİ", title);
            heading.setAlignment(Element.ALIGN_CENTER);
            heading.setSpacingBefore(8);
            heading.setSpacingAfter(12);
            document.add(heading);

            PdfPTable invoiceHeader = new PdfPTable(new float[] {2, 1});
            invoiceHeader.setWidthPercentage(100);
            addCell(invoiceHeader, "Fatura No: " + fatura.getId(), bold, LIGHT_COLOR);
            addCell(invoiceHeader, "Durum: " + fatura.getDurum().name(), bold, LIGHT_COLOR);
            document.add(invoiceHeader);

            addSectionTitle(document, "Abone & Sayaç Bilgileri", subtitle);
            PdfPTable details = new PdfPTable(new float[] {1, 2.1f, 1, 2.1f});
            details.setWidthPercentage(100);
            addDetail(details, "Ad Soyad", abone.getAdSoyad(), bold, regular);
            addDetail(details, "Abone No", abone.getAboneNo(), bold, regular);
            addDetail(details, "Abone Tipi", abone.getAboneTipi().name(), bold, regular);
            addDetail(details, "Adres", abone.getAdres(), bold, regular);
            addDetail(details, "Sayaç Seri No", sayac.getSeriNo(), bold, regular);
            addDetail(
                    details,
                    "Dönem",
                    fatura.getDonemBaslangic().format(DATE_FORMAT) + " - "
                            + fatura.getDonemBitis().format(DATE_FORMAT),
                    bold,
                    regular
            );
            addDetail(
                    details,
                    "Son Ödeme Tarihi",
                    fatura.getSonOdemeTarihi().format(DATE_FORMAT),
                    bold,
                    regular
            );
            addDetail(details, "Tarife Adı", tarife.getAd(), bold, regular);
            document.add(details);

            addSectionTitle(document, "Kademeli Hesaplama Dökümü", subtitle);
            PdfPTable calculation = new PdfPTable(new float[] {2.1f, 1.15f, 1.25f, 1.25f});
            calculation.setWidthPercentage(100);
            addCell(calculation, "Kademe Aralığı", bold, LIGHT_COLOR);
            addCell(calculation, "Tüketim m³", bold, LIGHT_COLOR);
            addCell(calculation, "Birim Fiyat TL", bold, LIGHT_COLOR);
            addCell(calculation, "Tutar TL", bold, LIGHT_COLOR);
            addCell(calculation, "Sabit Bedel", regular, Color.WHITE);
            addCell(calculation, "—", regular, Color.WHITE);
            addCell(calculation, "—", regular, Color.WHITE);
            addCell(calculation, money(tarife.getSabitBedel()), regular, Color.WHITE);
            for (TarifeKademe kademe : kademeler.stream()
                    .sorted(Comparator.comparing(TarifeKademe::getAltLimitM3))
                    .toList()) {
                BigDecimal tuketim = fatura.getTuketimM3();
                if (tuketim.compareTo(kademe.getAltLimitM3()) <= 0) {
                    continue;
                }
                BigDecimal kademeTuketimi = kademe.getUstLimitM3() == null
                        ? tuketim.subtract(kademe.getAltLimitM3())
                        : tuketim.min(kademe.getUstLimitM3()).subtract(kademe.getAltLimitM3());
                BigDecimal kademeTutari = kademeTuketimi.multiply(kademe.getBirimFiyat());
                String aralik = kademe.getAltLimitM3().stripTrailingZeros().toPlainString()
                        + " - "
                        + (kademe.getUstLimitM3() == null
                                ? "∞"
                                : kademe.getUstLimitM3().stripTrailingZeros().toPlainString());
                addCell(calculation, aralik, regular, Color.WHITE);
                addCell(calculation, quantity(kademeTuketimi), regular, Color.WHITE);
                addCell(calculation, unitPrice(kademe.getBirimFiyat()), regular, Color.WHITE);
                addCell(calculation, money(kademeTutari), regular, Color.WHITE);
            }
            PdfPCell totalLabel = new PdfPCell(new Phrase("GENEL TOPLAM (TL)", bold));
            totalLabel.setColspan(3);
            totalLabel.setBackgroundColor(LIGHT_COLOR);
            totalLabel.setPadding(7);
            calculation.addCell(totalLabel);
            addCell(calculation, money(fatura.getTutar()), bold, LIGHT_COLOR);
            document.add(calculation);

            if (fatura.getDurum() == FaturaDurum.ODENDI && !odemeler.isEmpty()) {
                Odeme odeme = odemeler.get(0);
                addSectionTitle(document, "Ödeme Bilgileri", subtitle);
                PdfPTable payment = new PdfPTable(2);
                payment.setWidthPercentage(100);
                addDetail(payment, "Referans No", odeme.getReferansNo(), bold, regular);
                addDetail(
                        payment,
                        "Ödeme Tarihi",
                        odeme.getOdemeZamani().format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm")),
                        bold,
                        regular
                );
                addDetail(payment, "Yöntem", odeme.getYontem().name(), bold, regular);
                addDetail(payment, "Ödenen Tutar", money(odeme.getTutar()) + " TL", bold, regular);
                document.add(payment);
            }

            document.close();
            return output.toByteArray();
        }
    }

    private void addSectionTitle(Document document, String text, Font font)
            throws DocumentException {
        Paragraph section = new Paragraph(text, font);
        section.setSpacingBefore(14);
        section.setSpacingAfter(6);
        document.add(section);
    }

    private void addDetail(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        addCell(table, label, labelFont, LIGHT_COLOR);
        addCell(table, value, valueFont, Color.WHITE);
    }

    private void addCell(PdfPTable table, String text, Font font, Color background) {
        PdfPCell cell = new PdfPCell(new Phrase(text == null ? "—" : text, font));
        cell.setBackgroundColor(background);
        cell.setPadding(7);
        cell.setBorderColor(new Color(225, 225, 225));
        table.addCell(cell);
    }

    private CellStyle createExcelHeaderStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();
        org.apache.poi.ss.usermodel.Font font = workbook.createFont();
        font.setBold(true);
        font.setColor(IndexedColors.WHITE.getIndex());
        style.setFont(font);
        style.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        return style;
    }

    private String latestPaymentReference(Long faturaId) {
        return odemeRepository.findByFaturaIdOrderByOdemeZamaniDesc(faturaId).stream()
                .findFirst()
                .map(Odeme::getReferansNo)
                .orElse("");
    }

    private String money(BigDecimal amount) {
        return formatDecimal(amount.setScale(2, RoundingMode.HALF_UP), "#,##0.00");
    }

    private String unitPrice(BigDecimal amount) {
        return formatDecimal(amount, "#,##0.0000");
    }

    private String quantity(BigDecimal amount) {
        return formatDecimal(amount, "#,##0.000");
    }

    private String formatDecimal(BigDecimal amount, String pattern) {
        DecimalFormat format = new DecimalFormat(
                pattern,
                DecimalFormatSymbols.getInstance(Locale.forLanguageTag("tr-TR"))
        );
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }

    private boolean isPersonel(Kullanici kullanici) {
        return kullanici.getRol() == Rol.ADMIN || kullanici.getRol() == Rol.PERSONEL;
    }

    private Kullanici findKullanici(String email) {
        return kullaniciRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Kullanıcı bulunamadı."));
    }
}
