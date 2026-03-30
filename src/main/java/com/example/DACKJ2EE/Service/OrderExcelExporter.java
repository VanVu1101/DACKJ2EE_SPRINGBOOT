package com.example.DACKJ2EE.Service;

import com.example.DACKJ2EE.Model.Order;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class OrderExcelExporter {
    private XSSFWorkbook workbook;
    private XSSFSheet sheet;
    private List<Order> listOrders;

    public OrderExcelExporter(List<Order> listOrders) {
        this.listOrders = listOrders;
        workbook = new XSSFWorkbook();
    }

    // Default constructor for Spring injection if needed, though we instantiate it manually usually
    public OrderExcelExporter() {
        workbook = new XSSFWorkbook();
    }

    public void setListOrders(List<Order> listOrders) {
        this.listOrders = listOrders;
    }

    private void writeHeaderLine() {
        sheet = workbook.createSheet("Orders");

        Row row = sheet.createRow(0);

        CellStyle style = workbook.createCellStyle();
        XSSFFont font = workbook.createFont();
        font.setBold(true);
        font.setFontHeight(16);
        style.setFont(font);

        createCell(row, 0, "Order ID", style);
        createCell(row, 1, "Date", style);
        createCell(row, 2, "Customer Name", style);
        createCell(row, 3, "Phone", style);
        createCell(row, 4, "Address", style);
        createCell(row, 5, "Payment Method", style);
        createCell(row, 6, "Total", style);
        createCell(row, 7, "Status", style);
    }

    private void createCell(Row row, int columnCount, Object value, CellStyle style) {
        sheet.autoSizeColumn(columnCount);
        Cell cell = row.createCell(columnCount);
        if (value instanceof Long) {
            cell.setCellValue((Long) value);
        } else if (value instanceof Double) {
            cell.setCellValue((Double) value);
        } else if (value instanceof Boolean) {
            cell.setCellValue((Boolean) value);
        } else {
            cell.setCellValue(value != null ? value.toString() : "");
        }
        cell.setCellStyle(style);
    }

    private void writeDataLines() {
        int rowCount = 1;

        CellStyle style = workbook.createCellStyle();
        XSSFFont font = workbook.createFont();
        font.setFontHeight(14);
        style.setFont(font);

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

        for (Order order : listOrders) {
            Row row = sheet.createRow(rowCount++);
            int columnCount = 0;

            createCell(row, columnCount++, order.getId(), style);

            String dateStr = "";
            if (order.getCreatedAt() != null) {
                dateStr = order.getCreatedAt().format(formatter);
            }
            createCell(row, columnCount++, dateStr, style);

            createCell(row, columnCount++, order.getCustomerName(), style);
            createCell(row, columnCount++, order.getPhone(), style);
            createCell(row, columnCount++, order.getAddress(), style);
            createCell(row, columnCount++, order.getPaymentMethod(), style);
            createCell(row, columnCount++, order.getTotal(), style);
            createCell(row, columnCount++, order.getStatus(), style);
        }
    }

    public void export(HttpServletResponse response) throws IOException {
        writeHeaderLine();
        writeDataLines();

        ServletOutputStream outputStream = response.getOutputStream();
        workbook.write(outputStream);
        workbook.close();
        outputStream.close();
    }
}

