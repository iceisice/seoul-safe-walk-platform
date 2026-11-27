package com.seoul.lighting.controller;

import com.seoul.lighting.repository.LightingRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class LightingController {

    private final LightingRepository lightingRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public LightingController(LightingRepository lightingRepository) {
        this.lightingRepository = lightingRepository;
    }

    @GetMapping(value = "/", produces = "text/html; charset=utf-8")
    @ResponseBody
    public String index() {
        return "<!DOCTYPE html>\n" +
               "<html lang=\"ko\">\n" +
               "<head>\n" +
               "    <meta charset=\"UTF-8\">\n" +
               "    <title>서울시 치안 인프라 통합 플랫폼</title>\n" +
               "    <script src=\"https://cdn.jsdelivr.net/npm/chart.js\"></script>\n" +
               "    <link rel=\"stylesheet\" href=\"https://unpkg.com/leaflet@1.9.4/dist/leaflet.css\" />\n" +
               "    <script src=\"https://unpkg.com/leaflet@1.9.4/dist/leaflet.js\"></script>\n" +
               "    <style>\n" +
               "        body { font-family: 'Malgun Gothic', sans-serif; background-color: #f1f3f5; margin: 0; padding: 20px; }\n" +
               "        .header { position: relative; text-align: center; padding: 30px; background: #2d3436; color: white; border-radius: 15px; margin-bottom: 25px; }\n" +
               "        .section-title { margin: 30px 0 15px 0; padding-left: 15px; border-left: 5px solid #2d3436; color: #2d3436; }\n" +
               "        .main-container { max-width: 1600px; margin: 0 auto; }\n" +
               "        \n" +
               "        /* 차트 레이아웃 */\n" +
               "        .chart-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 20px; margin-bottom: 20px; }\n" +
               "        .chart-card { background: white; padding: 20px; border-radius: 12px; box-shadow: 0 4px 10px rgba(0,0,0,0.05); }\n" +
               "        .chart-area { height: 280px; }\n" +
               "        \n" +
               "        /* 내비게이션 레이아웃 */\n" +
               "        .nav-grid { display: grid; grid-template-columns: 350px 1fr; gap: 20px; height: 700px; margin-top: 20px; }\n" +
               "        .sidebar { background: white; padding: 25px; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); display: flex; flex-direction: column; gap: 15px; }\n" +
               "        .map-box { background: white; border-radius: 12px; box-shadow: 0 4px 15px rgba(0,0,0,0.1); overflow: hidden; position: relative; }\n" +
               "        #map { width: 100%; height: 100%; }\n" +
               "        \n" +
               "        /* 공통 컴포넌트 */\n" +
               "        .btn { padding: 12px; border: none; border-radius: 8px; cursor: pointer; font-weight: bold; transition: 0.3s; width: 100%; }\n" +
               "        .btn-primary { background: #0984e3; color: white; }\n" +
               "        .btn-success { background: #27ae60; color: white; }\n" +
               "        .status-box { padding: 15px; background: #f8f9fa; border-left: 5px solid #0984e3; border-radius: 5px; font-size: 0.9em; }\n" +
               "        .info-btn { position: absolute; top: 20px; right: 20px; width: 40px; height: 40px; background: #636e72; color: white; border-radius: 50%; display: flex; align-items: center; justify-content: center; text-decoration: none; font-size: 20px; }\n" +
               "    </style>\n" +
               "</head>\n" +
               "<body>\n" +
               "<div class='main-container'>\n" +
               "    <div class='header'>\n" +
               "        <h1>📊 서울시 치안 통합 분석 & AI 안심 내비게이션</h1>\n" +
               "        <p>통합 안전 지수 공식: <strong>(보안등 밀도 × 0.6) + (CCTV 밀도 × 0.4)</strong></p>\n" +
               "        <a href='/info' class='info-btn'>?</a>\n" +
               "    </div>\n" +
               "\n" +
               "    <h2 class='section-title'>1. 자치구별 치안 인프라 지표 분석</h2>\n" +
               "    <div class='chart-grid'>\n" +
               "        <div class='chart-card'><h3>🔦 보안등 설치 현황</h3><div class='chart-area'><canvas id='lightChart'></canvas></div></div>\n" +
               "        <div class='chart-card'><h3>📹 CCTV 설치 현황</h3><div class='chart-area'><canvas id='cctvChart'></canvas></div></div>\n" +
               "        <div class='chart-card'><h3>📏 보안등 밀도 (개/㎢)</h3><div class='chart-area'><canvas id='lDenChart'></canvas></div></div>\n" +
               "        <div class='chart-card'><h3>👁️ CCTV 밀도 (개/㎢)</h3><div class='chart-area'><canvas id='cDenChart'></canvas></div></div>\n" +
               "    </div>\n" +
               "    <div class='chart-card' style='margin-bottom:40px; background:#f8fff9; border:2px solid #27ae60;'>\n" +
               "        <h3>🛡️ 자치구별 통합 안전 지수 (Safety Score)</h3>\n" +
               "        <div class='chart-area'><canvas id='safetyChart'></canvas></div>\n" +
               "    </div>\n" +
               "\n" +
               "    <h2 class='section-title'>2. AI 기반 야간 안심 귀가 경로 탐색</h2>\n" +
               "    <div class='nav-grid'>\n" +
               "        <div class='sidebar'>\n" +
               "            <h3>🚀 경로 탐색 제어</h3>\n" +
               "            <div class='status-box' id='instr'>지도를 클릭하여 <strong>출발지</strong>를 선택하세요.</div>\n" +
               "            <button class='btn btn-primary' onclick='resetSelection()'>위치 재설정</button>\n" +
               "            <button class='btn btn-success' id='findBtn' disabled onclick='findSafeRoute()'>안심 경로 찾기</button>\n" +
               "            <div id='resultInfo' style='display:none; margin-top:15px;'>\n" +
               "                <h4>📊 경로 비교 결과</h4>\n" +
               "                <p>🔵 최단 거리: <span id='distNormal'>-</span>m</p>\n" +
               "                <p>🟢 안심 거리: <span id='distSafe'>-</span>m</p>\n" +
               "                <small style='color:#666;'>* 안심 경로는 밝은 길 위주로 탐색되므로 최단 거리보다 약간 길 수 있습니다.</small>\n" +
               "            </div>\n" +
               "            <hr>\n" +
               "            <button class='btn' style='background:#2d3436; color:white;' onclick=\"window.open('/dark-gaps')\">🌑 서울시 암흑 구간 진단 맵</button>\n" +
               "            <button class='btn' style='background:#0984e3; color:white; margin-top:8px;' onclick=\"window.open('/lighting-map')\">🗺️ 서울시 보안등 GIS 분포 맵</button>\n" +               "        </div>\n" +
               "        <div class='map-box'>\n" +
               "            <div id='map'></div>\n" +
               "        </div>\n" +
               "    </div>\n" +
               "</div>\n" +
               "\n" +
               "<script>\n" +
               "    // 1. 차트 초기화\n" +
               "    async function loadCharts() {\n" +
               "        const [resL, resC, resLD, resCD, resS] = await Promise.all([\n" +
               "            fetch('/api/lighting/stats').then(r=>r.json()), fetch('/api/lighting/cctv-count').then(r=>r.json()),\n" +
               "            fetch('/api/lighting/density').then(r=>r.json()), fetch('/api/lighting/cctv-density').then(r=>r.json()),\n" +
               "            fetch('/api/lighting/safety').then(r=>r.json())\n" +
               "        ]);\n" +
               "        renderChart('lightChart', resL.map(i=>i.district), resL.map(i=>i.count), '보안등', '#0984e3');\n" +
               "        renderChart('cctvChart', resC.map(i=>i.district), resC.map(i=>i.count), 'CCTV', '#6c5ce7');\n" +
               "        renderChart('lDenChart', resLD.map(i=>i.district), resLD.map(i=>i.density), '밀도', '#00b894');\n" +
               "        renderChart('cDenChart', resCD.map(i=>i.district), resCD.map(i=>i.density), '밀도', '#e17055');\n" +
               "        renderChart('safetyChart', resS.map(i=>i.district), resS.map(i=>i.score), '지수', '#27ae60');\n" +
               "    }\n" +
               "    function renderChart(id, labels, data, label, color) {\n" +
               "        new Chart(document.getElementById(id), { type: 'bar', data: { labels: labels, datasets: [{ label: label, data: data, backgroundColor: color, borderRadius: 5 }] }, options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { display: false } } } });\n" +
               "    }\n" +
               "\n" +
               "    // 2. 지도 및 내비게이션 초기화\n" +
               "    const map = L.map('map').setView([37.5665, 126.9780], 12);\n" +
               "    L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png').addTo(map);\n" +
               "    let startPoint = null; let endPoint = null; let startMarker = null; let endMarker = null; let safeLine = null; let normalLine = null;\n" +
               "\n" +
               "    map.on('click', (e) => {\n" +
               "        if (!startPoint) {\n" +
               "            startPoint = e.latlng; startMarker = L.marker(startPoint).addTo(map).bindPopup('출발지').openPopup();\n" +
               "            document.getElementById('instr').innerHTML = '지도를 클릭하여 <strong>도착지</strong>를 선택하세요.';\n" +
               "        } else if (!endPoint) {\n" +
               "            endPoint = e.latlng; endMarker = L.marker(endPoint).addTo(map).bindPopup('도착지').openPopup();\n" +
               "            document.getElementById('instr').innerHTML = '준비 완료! <strong>안심 경로 찾기</strong>를 누르세요.';\n" +
               "            document.getElementById('findBtn').disabled = false;\n" +
               "        }\n" +
               "    });\n" +
               "    function resetSelection() {\n" +
               "        startPoint = null; endPoint = null;\n" +
               "        if (startMarker) map.removeLayer(startMarker); if (endMarker) map.removeLayer(endMarker);\n" +
               "        if (safeLine) map.removeLayer(safeLine); if (normalLine) map.removeLayer(normalLine);\n" +
               "        document.getElementById('instr').innerHTML = '지도를 클릭하여 <strong>출발지</strong>를 선택하세요.';\n" +
               "        document.getElementById('findBtn').disabled = true; document.getElementById('resultInfo').style.display = 'none';\n" +
               "    }\n" +
               "    async function findSafeRoute() {\n" +
               "        document.getElementById('instr').innerHTML = '⏳ AI가 가장 밝은 경로를 계산 중...';\n" +
               "        const url = `/api/routing/safe-path?sLat=${startPoint.lat}&sLon=${startPoint.lng}&eLat=${endPoint.lat}&eLon=${endPoint.lng}`;\n" +
               "        const res = await (await fetch(url)).json();\n" +
               "        if (res.status === 'success') {\n" +
               "            if (safeLine) map.removeLayer(safeLine); if (normalLine) map.removeLayer(normalLine);\n" +
               "            normalLine = L.polyline(res.normal_path, {color: '#3498db', weight: 4, opacity: 0.5}).addTo(map);\n" +
               "            safeLine = L.polyline(res.safe_path, {color: '#2ecc71', weight: 6, opacity: 0.9}).addTo(map);\n" +
               "            map.fitBounds(safeLine.getBounds());\n" +
               "            document.getElementById('distNormal').innerText = Math.round(res.normal_dist);\n" +
               "            document.getElementById('distSafe').innerText = Math.round(res.safe_dist);\n" +
               "            document.getElementById('resultInfo').style.display = 'block';\n" +
               "            document.getElementById('instr').innerHTML = '✅ 안심 경로 탐색 완료!';\n" +
               "        } else { alert('에러: ' + res.message); }\n" +
               "    }\n" +
               "    window.onload = () => { loadCharts(); };\n" +
               "</script>\n" +
               "</body></html>";
    }

    @GetMapping("/api/routing/safe-path")
    @ResponseBody
    public Map<String, Object> getSafeRoute(@RequestParam double sLat, @RequestParam double sLon,
                                            @RequestParam double eLat, @RequestParam double eLon) {
        try {
            ProcessBuilder pb = new ProcessBuilder("python", "C:/Users/iceis/gemini/find_safe_route.py", 
                    String.valueOf(sLat), String.valueOf(sLon), String.valueOf(eLat), String.valueOf(eLon));
            Process p = pb.start();
            BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream()));
            String line; StringBuilder output = new StringBuilder();
            while ((line = in.readLine()) != null) { output.append(line); }
            return objectMapper.readValue(output.toString(), Map.class);
        } catch (Exception e) {
            Map<String, Object> err = new HashMap<>();
            err.put("status", "error"); err.put("message", e.getMessage());
            return err;
        }
    }

    @GetMapping(value = "/dark-gaps", produces = "text/html; charset=utf-8")
    @ResponseBody
    public String getDarkGaps() {
        try { return new String(Files.readAllBytes(Paths.get("C:/Users/iceis/gemini/seoul_dark_gap_map.html")), "UTF-8"); }
        catch (Exception e) { return "<h2>지도를 불러올 수 없습니다.</h2>"; }
    }
    @GetMapping(value = "/lighting-map", produces = "text/html; charset=utf-8")
    @ResponseBody
    public String getLightingMap() {
        try { return new String(Files.readAllBytes(Paths.get("C:/Users/iceis/gemini/seoul_lighting_map.html")), "UTF-8"); }
        catch (Exception e) { return "<h2>지도를 불러올 수 없습니다.</h2>"; }
    }

    @GetMapping(value = "/info", produces = "text/html; charset=utf-8")
    @ResponseBody
    public String getInfo() {
        return "<!DOCTYPE html><html lang=\"ko\"><head><meta charset=\"UTF-8\"><title>플랫폼 안내</title>" +
               "<style>body{font-family:'Malgun Gothic',sans-serif;background:#f1f3f5;padding:40px;}" +
               ".card{max-width:800px;margin:0 auto;background:white;padding:35px;border-radius:15px;box-shadow:0 4px 15px rgba(0,0,0,0.08);}" +
               "h1{color:#2d3436;border-bottom:3px solid #27ae60;padding-bottom:12px;}h3{color:#0984e3;margin-top:25px;}" +
               "p,li{line-height:1.7;color:#444;}.back{display:inline-block;margin-top:25px;padding:10px 20px;background:#2d3436;color:white;text-decoration:none;border-radius:8px;}</style></head>" +
               "<body><div class='card'><h1>🛡️ 서울시 치안 인프라 통합 분석 & AI 안심 내비게이션 안내</h1>" +
               "<h3>1. 통합 안전 지수 (Safety Score) 산출 공식</h3>" +
               "<p><strong>통합 안전 지수 = (보안등 밀도 × 0.6) + (CCTV 밀도 × 0.4)</strong><br>야간 보행 시 시야 확보에 직접적인 영향을 미치는 보안등에 60%, 범죄 억제 및 사후 대응을 위한 CCTV에 40%의 가중치를 부여하여 자치구별 안전 수준을 정량화했습니다.</p>" +
               "<h3>2. AI 안심 경로 탐색 알고리즘</h3>" +
               "<p>서울시 보행자 도로망(OSMnx)에 보안등·CCTV 공간 좌표(GeoPandas)를 매핑한 뒤, 물리적 거리에 조도·치안 가중치를 결합한 다익스트라(Dijkstra) 알고리즘으로 야간 최적 안전 경로를 도출합니다.</p>" +
               "<h3>3. 활용 공공데이터 출처</h3>" +
               "<ul><li>서울시 보안등 위치 및 설치 현황 데이터 (좌표계 변환 및 도로망 엣지 정합성 보정 적용)</li>" +
               "<li>서울시 자치구별 연도별 CCTV 설치 현황 데이터</li></ul>" +
               "<a href='/' class='back'>← 대시보드로 돌아가기</a></div></body></html>";
    }

    @GetMapping("/api/lighting/stats") @ResponseBody
    public List<Map<String, Object>> getDistrictStats() { return convertToMapList(lightingRepository.countByDistrict(), "district", "count"); }
    @GetMapping("/api/lighting/cctv-count") @ResponseBody
    public List<Map<String, Object>> getCctvCountStats() { return convertToMapList(lightingRepository.cctvCountByDistrict(), "district", "count"); }
    @GetMapping("/api/lighting/density") @ResponseBody
    public List<Map<String, Object>> getDensityStats() { return convertToMapList(lightingRepository.densityByDistrict(), "district", "density"); }
    @GetMapping("/api/lighting/cctv-density") @ResponseBody
    public List<Map<String, Object>> getCctvDensityStats() { return convertToMapList(lightingRepository.cctvDensityByDistrict(), "district", "density"); }
    @GetMapping("/api/lighting/safety") @ResponseBody
    public List<Map<String, Object>> getSafetyStats() { return convertToMapList(lightingRepository.safetyScoreByDistrict(), "district", "score"); }

    private List<Map<String, Object>> convertToMapList(List<Object[]> results, String key1, String key2) {
        List<Map<String, Object>> stats = new ArrayList<>();
        for (Object[] result : results) {
            Map<String, Object> map = new HashMap<>();
            map.put(key1, result[0]); map.put(key2, result[1]);
            stats.add(map);
        }
        return stats;
    }
}
