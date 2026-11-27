import geopandas as gpd
import pandas as pd
from shapely.geometry import Point

def preprocess_full():
    shp_path = 'C:/Users/iceis/gemini/A077_P/A077_P.shp'
    output_path = 'C:/Users/iceis/gemini/A077_P_processed.xlsx'
    
    print(">>> [Python] 전체 Shapefile 데이터(2,345건) 로드 중...")
    gdf = gpd.read_file(shp_path, encoding='cp949')
    
    # 서울시 구 경계 데이터 로드
    url = "https://raw.githubusercontent.com/southkorea/seoul-maps/master/kostat/2013/json/seoul_municipalities_geo_simple.json"
    seoul_gdf = gpd.read_file(url)

    # 좌표계 변환 및 공간 결합
    print(">>> [Python] 좌표 분석 및 자치구 매핑 중...")
    if gdf.crs is None:
        gdf.set_crs(epsg=2093, inplace=True) # 서울시 보안등 표준 좌표계(EPSG:2093) 적용
    
    # 위경도로 변환하여 구 경계와 대조
    gdf_4326 = gdf.to_crs(epsg=4326)
    joined_gdf = gpd.sjoin(gdf_4326, seoul_gdf, how="left", predicate="intersects")
    
    # 서울시 자치구별 면적 데이터 (단위: km2, 2023 통계 기준)
    area_map = {
        '종로구': 23.91, '중구': 9.96, '용산구': 21.87, '성동구': 16.86,
        '광진구': 17.06, '동대문구': 14.22, '중랑구': 18.50, '성북구': 24.58,
        '강북구': 23.60, '도봉구': 20.65, '노원구': 35.44, '은평구': 29.71,
        '서대문구': 17.63, '마포구': 23.85, '양천구': 17.41, '강서구': 41.45,
        '구로구': 20.12, '금천구': 13.02, '영등포구': 24.55, '동작구': 16.35,
        '관악구': 29.57, '서초구': 46.98, '강남구': 39.50, '송파구': 33.87, '강동구': 24.59
    }
    
    # 엑셀 파일로부터 실제 CCTV 데이터 로드
    cctv_file = "C:/Users/iceis/gemini/서울시 자치구 (연도별) CCTV 설치현황('25.12.31 기준).xlsx"
    print(f">>> [Python] 실제 CCTV 데이터 로드 중: {cctv_file}")
    
    try:
        # 엑셀 구조 분석 결과: 2행부터 데이터, 1열(구분), 2열(총계)
        df_cctv_raw = pd.read_excel(cctv_file, skiprows=2)
        # 필요한 컬럼만 추출 (첫 번째 컬럼: 자치구명, 두 번째 컬럼: 총계)
        df_cctv_clean = df_cctv_raw.iloc[:, [1, 2]]
        df_cctv_clean.columns = ['DISTRICT', 'CCTV_TOTAL']
        # 모든 공백 제거 (글자 사이 공백 포함) 및 딕셔너리 변환
        df_cctv_clean['DISTRICT'] = df_cctv_clean['DISTRICT'].str.replace(' ', '')
        cctv_map = df_cctv_clean.set_index('DISTRICT')['CCTV_TOTAL'].to_dict()
    except Exception as e:
        print(f">>> [Error] CCTV 파일 읽기 실패: {e}")
        cctv_map = {}

    # 결과 데이터프레임 생성
    df_result = pd.DataFrame(gdf)
    df_result['DISTRICT'] = joined_gdf['name'].fillna("미분류")
    df_result['AREA'] = df_result['DISTRICT'].map(area_map).fillna(0)
    df_result['CCTV_CNT'] = df_result['DISTRICT'].map(cctv_map).fillna(0)
    
    # 안전 점수 계산을 위한 기초 통계 계산 (구별 보안등 개수 산출)
    district_counts = df_result['DISTRICT'].value_counts().to_dict()
    
    # 구별 밀도 및 안전 점수 계산 함수
    def calculate_safety(row):
        dist = row['DISTRICT']
        if dist == "미분류" or row['AREA'] == 0:
            return 0
        
        # 1. 보안등 밀도 (개/km2)
        l_density = district_counts.get(dist, 0) / row['AREA']
        # 2. CCTV 밀도 (개/km2)
        c_density = row['CCTV_CNT'] / row['AREA']
        
        # 가중치 적용 (보안등 0.6, CCTV 0.4)
        # 각 지표의 스케일이 다르므로 정규화가 필요할 수 있으나, 우선 요청하신 공식대로 적용
        score = (l_density * 0.6) + (c_density * 0.4)
        return round(score, 2)

    df_result['SAFETY_SCORE'] = df_result.apply(calculate_safety, axis=1)
    df_result['CCTV_DENSITY'] = df_result.apply(lambda r: round(r['CCTV_CNT']/r['AREA'], 2) if r['AREA'] > 0 else 0, axis=1)
    
    # 자바 호환을 위해 XCE, YCE 컬럼이 없다면 geometry에서 추출 (필수)
    if 'XCE' not in df_result.columns:
        df_result['XCE'] = gdf.geometry.x
        df_result['YCE'] = gdf.geometry.y

    print(f">>> [Python] 분석 완료! 자치구별 분포:\n{df_result['DISTRICT'].value_counts()}")
    
    df_result.to_excel(output_path, index=False)
    print(f">>> [SUCCESS] 전체 데이터 전처리 완료: {output_path}")

if __name__ == "__main__":
    preprocess_full()
