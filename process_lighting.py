import geopandas as gpd
import folium
from folium.plugins import MarkerCluster
import pandas as pd
import json
import requests
import branca.colormap as cm
from folium import Element

def create_lighting_map():
    # 1. 파일 경로 설정
    shp_path = 'C:/Users/iceis/gemini/A077_P/A077_P.shp'
    cctv_file = "C:/Users/iceis/gemini/서울시 자치구 (연도별) CCTV 설치현황('25.12.31 기준).xlsx"
    geojson_url = "https://raw.githubusercontent.com/southkorea/seoul-maps/master/kostat/2013/json/seoul_municipalities_geo.json"
    output_path = 'C:/Users/iceis/gemini/seoul_lighting_map.html'
    
    area_map = {
        '종로구': 23.91, '중구': 9.96, '용산구': 21.87, '성동구': 16.86,
        '광진구': 17.06, '동대문구': 14.22, '중랑구': 18.50, '성북구': 24.58,
        '강북구': 23.60, '도봉구': 20.65, '노원구': 35.44, '은평구': 29.71,
        '서대문구': 17.63, '마포구': 23.85, '양천구': 17.41, '강서구': 41.45,
        '구로구': 20.12, '금천구': 13.02, '영등포구': 24.55, '동작구': 16.35,
        '관악구': 29.57, '서초구': 46.98, '강남구': 39.50, '송파구': 33.87, '강동구': 24.59
    }

    # 2. 데이터 처리
    try:
        df_cctv = pd.read_excel(cctv_file, skiprows=2).iloc[:, [1, 2]]
        df_cctv.columns = ['name', 'total']
        df_cctv['name'] = df_cctv['name'].str.replace(' ', '')
        df_cctv['area'] = df_cctv['name'].map(area_map)
        df_cctv['density'] = df_cctv['total'] / df_cctv['area']
    except:
        df_cctv = pd.DataFrame()

    # 3. 보안등 데이터 로드 및 좌표 변환
    print(">>> [GIS] 데이터 로드 및 정밀 보정 중...")
    gdf_light = gpd.read_file(shp_path, encoding='cp949')
    proj_bessel = "+proj=tmerc +lat_0=38 +lon_0=127 +k=1 +x_0=200000 +y_0=500000 +ellps=bessel +units=m +no_defs +towgs84=-115.8,474.99,674.11,1.16,-2.31,-1.63,6.43"
    if gdf_light.crs is None:
        gdf_light.set_crs(proj_bessel, allow_override=True, inplace=True)
    gdf_light = gdf_light.to_crs(epsg=4326)

    # 4. 자치구 경계 데이터 로드 및 정밀 수동 보정 (위로 30m 이동 적용)
    response = requests.get(geojson_url)
    geo_json_data = response.json()
    
    # 위도 보정값을 0.00266으로 상향 조정 (약 30m 북쪽 이동)
    lat_shift = 0.00266 
    lon_shift = -0.00183 
    
    def apply_shift(coords):
        if isinstance(coords[0], list):
            return [apply_shift(c) for c in coords]
        else:
            return [coords[0] + lon_shift, coords[1] + lat_shift]

    for feature in geo_json_data['features']:
        feature['geometry']['coordinates'] = apply_shift(feature['geometry']['coordinates'])

    # 5. 자치구별 보안등 집계
    gdf_districts = gpd.read_file(json.dumps(geo_json_data))
    joined = gpd.sjoin(gdf_light, gdf_districts, how="inner", predicate="within")
    light_counts = joined.groupby('name').size().to_dict()

    # 데이터 통합
    safety_scores = []
    cctv_dens_dict = df_cctv.set_index('name')['density'].to_dict()
    cctv_total_dict = df_cctv.set_index('name')['total'].to_dict()

    for feature in geo_json_data['features']:
        gu_name = feature['properties']['name']
        area = area_map.get(gu_name, 1)
        c_dens = cctv_dens_dict.get(gu_name, 0)
        l_count = light_counts.get(gu_name, 0)
        l_dens = l_count / area
        score = (l_dens * 0.6) + (c_dens * 0.4)
        
        feature['properties'].update({
            'cctv_total': int(cctv_total_dict.get(gu_name, 0)),
            'cctv_density': round(c_dens, 2),
            'light_total': int(l_count),
            'light_density': round(l_dens, 2),
            'safety_score': round(score, 2)
        })
        safety_scores.append(score)

    colormap = cm.LinearColormap(
        colors=['#d73027', '#f46d43', '#fdae61', '#fee08b', '#d9ef8b', '#a6d96a', '#66bd63', '#1a9850'],
        vmin=min(safety_scores), vmax=max(safety_scores),
        caption='통합 안전 지수 (Safety Score)'
    )

    # 6. 지도 생성
    m = folium.Map(location=[37.5665, 126.9780], zoom_start=11, tiles='CartoDB positron')

    m.get_root().header.add_child(Element("""
        <style>
            path { outline: none !important; }
            .leaflet-interactive:focus { outline: none !important; }
            svg { outline: none !important; }
        </style>
    """))

    # 7. 레이어 추가
    folium.GeoJson(
        geo_json_data,
        name='서울시 자치구 안전 분석',
        style_function=lambda x: {
            'fillColor': colormap(x['properties']['safety_score']),
            'color': '#444444',
            'weight': 1,
            'fillOpacity': 0.6
        },
        tooltip=folium.GeoJsonTooltip(
            fields=['name', 'light_total', 'light_density', 'cctv_total', 'cctv_density', 'safety_score'],
            aliases=['자치구: ', '보안등 개수: ', '보안등 밀도: ', 'CCTV 개수: ', 'CCTV 밀도: ', '통합 안전 지수: '],
            localize=True, sticky=False, labels=True,
            style="background-color: white; border: 1px solid black; border-radius: 5px; padding: 10px;"
        ),
        highlight_function=lambda x: {'weight': 3, 'color': '#000', 'fillOpacity': 0.7}
    ).add_to(m)

    colormap.add_to(m)

    # 8. 마커 클러스터
    marker_cluster = MarkerCluster(name='보안등 상세 위치', show=True).add_to(m)
    sample_light = gdf_light.head(10000) 
    for idx, row in sample_light.iterrows():
        if row.geometry:
            folium.CircleMarker(
                location=[row.geometry.y, row.geometry.x],
                radius=1.5, color='red', fill=True, fill_color='red', fill_opacity=0.7,
                popup=f"보안등 ID: {row.get('MGRNU')}"
            ).add_to(marker_cluster)

    folium.LayerControl().add_to(m)
    m.save(output_path)
    print(f">>> [SUCCESS] 위로 30m 정밀 이동 보정 완료")

if __name__ == "__main__":
    create_lighting_map()
