package com.seoul.lighting.service;

import com.seoul.lighting.entity.Lighting;
import com.seoul.lighting.repository.LightingRepository;
import com.seoul.lighting.util.CoordinateConverter;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Component
public class LightingDataLoader implements CommandLineRunner {

    private final LightingRepository lightingRepository;

    public LightingDataLoader(LightingRepository lightingRepository) {
        this.lightingRepository = lightingRepository;
    }

    @Override
    public void run(String... args) {
        // Python으로 전처리된 새로운 엑셀 파일을 읽습니다.
        String excelPath = "C:/Users/iceis/gemini/A077_P_processed.xlsx"; 
        File file = new File(excelPath);
        if (!file.exists()) {
            System.err.println(">>> [FAIL] 전처리된 파일을 찾을 수 없습니다: " + excelPath);
            return;
        }

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis)) {
            
            lightingRepository.deleteAll(); 
            Sheet sheet = workbook.getSheetAt(0);
            List<Lighting> lightingList = new ArrayList<>();
            DataFormatter formatter = new DataFormatter();

            // 헤더에서 컬럼 인덱스 찾기
            Row header = sheet.getRow(0);
            int districtColIdx = -1;
            int areaColIdx = -1;
            int cctvCntColIdx = -1;
            int cctvDensityColIdx = -1;
            int safetyScoreColIdx = -1;

            for (int c = 0; c < header.getLastCellNum(); c++) {
                String colName = formatter.formatCellValue(header.getCell(c));
                if ("DISTRICT".equalsIgnoreCase(colName)) districtColIdx = c;
                if ("AREA".equalsIgnoreCase(colName)) areaColIdx = c;
                if ("CCTV_CNT".equalsIgnoreCase(colName)) cctvCntColIdx = c;
                if ("CCTV_DENSITY".equalsIgnoreCase(colName)) cctvDensityColIdx = c;
                if ("SAFETY_SCORE".equalsIgnoreCase(colName)) safetyScoreColIdx = c;
            }

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String district = (districtColIdx != -1) ? formatter.formatCellValue(row.getCell(districtColIdx)) : "미분류";
                Double area = getDoubleValue(row, areaColIdx, formatter);
                Double cctvCnt = getDoubleValue(row, cctvCntColIdx, formatter);
                Double cctvDensity = getDoubleValue(row, cctvDensityColIdx, formatter);
                Double safetyScore = getDoubleValue(row, safetyScoreColIdx, formatter);
                
                String mgrnu = formatter.formatCellValue(row.getCell(0));
                String esbYmd = formatter.formatCellValue(row.getCell(3));
                String xStr = formatter.formatCellValue(row.getCell(5)).replaceAll("[^0-9.]", "");
                String yStr = formatter.formatCellValue(row.getCell(6)).replaceAll("[^0-9.]", "");
                
                Double xce = xStr.isEmpty() ? 0.0 : Double.parseDouble(xStr);
                Double yce = yStr.isEmpty() ? 0.0 : Double.parseDouble(yStr);

                if (!mgrnu.isEmpty()) {
                    Lighting lighting = new Lighting(mgrnu, esbYmd, "서울시", district, xce, yce, area, cctvCnt, cctvDensity, safetyScore);
                    if (xce > 100000) {
                        double[] latLon = CoordinateConverter.convert(xce, yce);
                        lighting.setLat(latLon[0]);
                        lighting.setLon(latLon[1]);
                    }
                    lightingList.add(lighting);
                }

                if (lightingList.size() >= 500) {
                    lightingRepository.saveAll(lightingList);
                    lightingList.clear();
                }
            }
            lightingRepository.saveAll(lightingList);
            System.out.println(">>> [SUCCESS] 전처리 데이터 DB 적재 완료!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private Double getDoubleValue(Row row, int idx, DataFormatter formatter) {
        if (idx == -1 || row.getCell(idx) == null) return 0.0;
        String val = formatter.formatCellValue(row.getCell(idx)).replaceAll("[^0-9.]", "");
        return val.isEmpty() ? 0.0 : Double.parseDouble(val);
    }
}
