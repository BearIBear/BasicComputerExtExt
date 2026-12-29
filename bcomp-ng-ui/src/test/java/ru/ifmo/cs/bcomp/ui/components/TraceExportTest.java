package ru.ifmo.cs.bcomp.ui.components;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.w3c.dom.Document;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.File;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static org.junit.Assert.*;

public class TraceExportTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void testExportToCsvWritesUtf8WithBom() throws Exception {
        File csvFile = tmp.newFile("trace.csv");
        String sample = "Команда,Адрес,Значение\nLD #1,010,A001\n";

        TraceView.exportToCsv(sample, csvFile);

        byte[] raw = Files.readAllBytes(csvFile.toPath());
        assertTrue("CSV must include UTF-8 BOM", raw.length >= 3);
        assertEquals((byte) 0xEF, raw[0]);
        assertEquals((byte) 0xBB, raw[1]);
        assertEquals((byte) 0xBF, raw[2]);

        String decoded = new String(raw, 3, raw.length - 3, StandardCharsets.UTF_8);
        assertEquals(sample, decoded);
    }

    @Test
    public void testExportToXlsxCreatesValidOoxmlZip() throws Exception {
        File xlsxFile = tmp.newFile("trace.xlsx");
        String sample = "Команда,Примечание\nCMP <A & B>,\"тест\" 'ок'\n";

        TraceView.exportToXlsx(sample, xlsxFile);

        String[] requiredEntries = {
                "[Content_Types].xml",
                "_rels/.rels",
                "xl/workbook.xml",
                "xl/_rels/workbook.xml.rels",
                "xl/worksheets/sheet1.xml"
        };

        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setNamespaceAware(true);
        DocumentBuilder db = dbf.newDocumentBuilder();

        try (ZipFile zip = new ZipFile(xlsxFile)) {
            for (String entryName : requiredEntries) {
                ZipEntry entry = zip.getEntry(entryName);
                assertNotNull("Missing required XLSX entry: " + entryName, entry);
                try (InputStream is = zip.getInputStream(entry)) {
                    Document doc = db.parse(is);
                    assertNotNull("Failed to parse XML entry: " + entryName, doc.getDocumentElement());
                }
            }

            ZipEntry sheetEntry = zip.getEntry("xl/worksheets/sheet1.xml");
            try (InputStream is = zip.getInputStream(sheetEntry)) {
                byte[] bytes = new byte[4096];
                StringBuilder sb = new StringBuilder();
                int read;
                while ((read = is.read(bytes)) != -1) {
                    sb.append(new String(bytes, 0, read, StandardCharsets.UTF_8));
                }
                String xml = sb.toString();
                assertTrue(xml.contains("r=\"A1\""));
                assertTrue(xml.contains("r=\"B2\""));
                assertTrue(xml.contains("CMP &lt;A &amp; B&gt;"));
                assertTrue(xml.contains("&quot;тест&quot; &apos;ок&apos;"));
            }
        }
    }
}
