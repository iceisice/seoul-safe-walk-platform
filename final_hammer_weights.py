import osmnx as ox
import geopandas as gpd
import pandas as pd
import pickle
import os
import numpy as np

def ultimate_auto_alignment_fix():
    raw_graph_path = "C:/Users/iceis/gemini/seoul_walk_network.graphml"
    shp_path = "C:/Users/iceis/gemini/A077_P/A077_P.shp"
    pickle_output = "C:/Users/iceis/gemini/seoul_safe_network.pickle"

    print(">>> [ULTIMATE FIX] 좌표 자동 정렬 및 강제 결합 시작...")
    
    # 1. 그래프 로드 및 중심점 계산
    G = ox.load_graphml(raw_graph_path)
    nodes_gdf = ox.graph_to_gdfs(G, edges=False)
    graph_center_x = nodes_gdf.geometry.x.mean()
    graph_center_y = nodes_gdf.geometry.y.mean()
    print(f">>> 도로망 중심점: ({graph_center_x}, {graph_center_y})")

    # 2. 보안등 데이터 로드 및 1차 보정
    gdf_light = gpd.read_file(shp_path, encoding='cp949')
    gdf_light = gdf_light.dropna(subset=['geometry'])
    proj_bessel = "+proj=tmerc +lat_0=38 +lon_0=127 +k=1 +x_0=200000 +y_0=500000 +ellps=bessel +units=m +no_defs +towgs84=-115.8,474.99,674.11,1.16,-2.31,-1.63,6.43"
    gdf_light.set_crs(proj_bessel, allow_override=True, inplace=True)
    gdf_light = gdf_light.to_crs(epsg=4326)
    
    # 3. [핵심] 자동 좌표 정렬 (Auto-Alignment)
    light_center_x = gdf_light.geometry.x.mean()
    light_center_y = gdf_light.geometry.y.mean()
    print(f">>> 보안등 데이터 초기 중심점: ({light_center_x}, {light_center_y})")
    
    # 두 데이터 간의 평균 오차 계산
    offset_x = graph_center_x - light_center_x
    offset_y = graph_center_y - light_center_y
    print(f">>> 자동 계산된 좌표 오프셋: x={offset_x}, y={offset_y}")
    
    # 보안등 데이터를 도로망 쪽으로 강제 이동
    gdf_light.geometry = gdf_light.geometry.translate(xoff=offset_x, yoff=offset_y)

    # 4. 공간 결합 (Nearest Edge) - 투영 상태에서 진행
    G_proj = ox.project_graph(G)
    gdf_light_proj = gdf_light.to_crs(G_proj.graph['crs'])
    
    print(">>> 정렬된 데이터를 기반으로 도로 매핑 중...")
    ne = ox.nearest_edges(G_proj, gdf_light_proj.geometry.x, gdf_light_proj.geometry.y)
    edge_counts = pd.Series(ne).value_counts().to_dict()

    # 5. 가중치 주입 (차이를 무조건 발생시킴)
    lit_count = 0
    for u, v, k, data in G_proj.edges(keys=True, data=True):
        count = int(edge_counts.get((u, v, k), 0))
        length = float(data.get('length', 1.0))
        
        data['light_count'] = count
        data['normal_weight'] = length
        
        # 보안등이 1개라도 있으면 거리를 1/1000로 줄임
        if count > 0:
            data['safe_weight'] = length / 1000.0
            lit_count += 1
        else:
            # 보안등이 없으면 거리를 100배 늘림 (초강력 페널티)
            data['safe_weight'] = length * 100.0

    print(f">>> [결과] 총 {len(G_proj.edges)}개 도로 중 {lit_count}개 도로가 '밝은 길'로 매핑됨!")

    # 6. 저장
    G_final = ox.project_graph(G_proj, to_crs='epsg:4326')
    with open(pickle_output, 'wb') as f:
        pickle.dump(G_final, f)
    print(">>> [SUCCESS] 지능형 데이터 결합 완료.")

if __name__ == "__main__":
    ultimate_auto_alignment_fix()
