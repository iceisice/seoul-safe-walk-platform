import osmnx as ox
import networkx as nx
import sys
import json
import pickle
import os

def find_route(start_lat, start_lon, end_lat, end_lon):
    pickle_path = "C:/Users/iceis/gemini/seoul_safe_network.pickle"
    
    try:
        # 1. 정제된 피클 데이터 로드
        with open(pickle_path, 'rb') as f:
            G = pickle.load(f)

        # 2. 노드 찾기
        orig_node = ox.nearest_nodes(G, start_lon, start_lat)
        dest_node = ox.nearest_nodes(G, end_lon, end_lat)
        
        # 3. 알고리즘 실행 (Dijkstra)
        # 이제 weight가 숫자이므로 정확하게 작동함
        safe_route = nx.shortest_path(G, orig_node, dest_node, weight='safe_weight')
        normal_route = nx.shortest_path(G, orig_node, dest_node, weight='normal_weight')
        
        def get_coords(route):
            return [[G.nodes[node]['y'], G.nodes[node]['x']] for node in route]
        
        def get_actual_dist(route):
            dist = 0
            for u, v in zip(route[:-1], route[1:]):
                edge_data = G.get_edge_data(u, v)
                if edge_data:
                    # MultiDiGraph 대응
                    dist += min(d.get('length', 0) for d in edge_data.values())
            return dist
        
        result = {
            "status": "success",
            "safe_path": get_coords(safe_route),
            "normal_path": get_coords(normal_route),
            "safe_dist": round(get_actual_dist(safe_route), 1),
            "normal_dist": round(get_actual_dist(normal_route), 1)
        }
        print(json.dumps(result))
        
    except Exception as e:
        print(json.dumps({"status": "error", "message": str(e)}))

if __name__ == "__main__":
    if len(sys.argv) >= 5:
        find_route(float(sys.argv[1]), float(sys.argv[2]), float(sys.argv[3]), float(sys.argv[4]))
    else:
        # 테스트 기본값
        find_route(37.4979, 127.0276, 37.4934, 127.0141)
