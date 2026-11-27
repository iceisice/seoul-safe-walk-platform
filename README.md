# 🌙 서울시 통합 안전 지수 시각화 대시보드 및 지능형 안심귀갓길 시스템

서울시 공공 공간정보(보안등, CCTV, 인구통계)와 OpenStreetMap(OSMnx) 도보 도로망 데이터를 결합하여, 자치구별 치안 인프라 현황을 분석하고 야간 보행자에게 밝고 안전한 귀가 경로를 추천하는 GIS 기반 웹 플랫폼입니다.

---

## 📌 주요 기능

1. **자치구별 치안 인프라 통합 분석 대시보드**
   * 서울시 25개 자치구별 보안등·CCTV 설치 수량, 면적당 밀도, 통합 안전 지수를 Chart.js로 시각화
   * Spring Boot JPA + H2 Database 기반 REST API (`/api/lighting/*`) 제공
2. **AI 기반 야간 안심 귀가 경로 탐색 (최단 경로 vs 안심 경로)**
   * 출발지·도착지 좌표 입력 시 Python(`OSMnx`, `NetworkX`) 경로 탐색 엔진을 호출하여 두 가지 경로를 동시 산출
   * **최단 경로(파란색):** 물리적 이동 거리 기준 최단 경로
   * **안심 경로(초록색):** 도로별 보안등 매핑 가중치를 적용하여 어두운 사각지대를 우회하는 안전 경로
3. **GIS 공간 분석 지도 제공**
   * **서울시 암흑 구간 진단 맵 (`/dark-gaps`):** 도보 도로망 중 50m 이상 보안등이 부재한 취약 구간 추출
   * **서울시 보안등 GIS 분포 맵 (`/lighting-map`):** 자치구별 보안등 설치 분포 인터랙티브 지도

---

## 🛠️ 기술 스택

* **Backend:** Java 17, Spring Boot, Spring Data JPA, H2 Database
* **Frontend:** HTML5, JavaScript (ES6+), Leaflet.js, Chart.js
* **GIS & Data Engineering:** Python 3, GeoPandas, OSMnx, NetworkX, Folium, Pandas

---

## ⚙️ 데이터 전처리 및 파이프라인 구조

1. **좌표계 변환 및 중심점 정렬 (`preprocess_lighting.py`, `process_lighting.py`)**
   * 한국 표준 측지계(`EPSG:2093` 등) 원본 공간 데이터를 웹 표준 위·경도(`WGS84 / EPSG:4326`)로 변환
   * 폴리곤 중심점(Centroid) 추출 및 서울시 도보 도로망 엣지(`nearest_edges`) 매핑
2. **안전 가중치 산출 및 경로 탐색 (`final_hammer_weights.py`, `find_safe_route.py`)**
   * 도로 구간별 보안등 밀집도에 따른 가중치(`safe_weight`) 부여 후 다익스트라(Dijkstra) 기반 최적 경로 JSON 반환
3. **웹 서비스 연동 (`LightingController.java`)**
   * `ProcessBuilder`를 통해 Python 경로 탐색 스크립트와 실시간 연동 및 Leaflet 폴리라인 렌더링

---

## 🚀 실행 방법

> **※ 대용량 공간 데이터 안내:** GitHub 용량 정책(100MB 제한)에 따라 전처리된 도로망 그래프(`*.graphml`, `*.pickle`, 각 90~250MB) 및 원본 공간 데이터는 저장소에서 제외되었습니다.

1. **도로망 가중치 네트워크 생성:** 원본 보안등 데이터 준비 후 `preprocess_lighting.py` → `process_lighting.py` → `final_hammer_weights.py` 순으로 실행하여 `seoul_safe_network.pickle` 생성
2. **경로 설정:** `LightingController.java` 내 Python 스크립트 및 HTML 시각화 파일 경로를 로컬 환경에 맞게 지정
3. **서버 실행:** `lighting` 디렉토리에서 Spring Boot 애플리케이션(`LightingApplication.java`) 실행 (기본 포트: `8086`)
4. **웹 접속:** 브라우저에서 `http://localhost:8086` 접속
