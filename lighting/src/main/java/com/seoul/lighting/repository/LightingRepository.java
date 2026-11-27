package com.seoul.lighting.repository;

import com.seoul.lighting.entity.Lighting;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import org.springframework.data.jpa.repository.Query;
import java.util.List;

@Repository
public interface LightingRepository extends JpaRepository<Lighting, String> {
    
    @Query("SELECT l.district, COUNT(l) as cnt FROM Lighting l WHERE l.district != '미분류' GROUP BY l.district ORDER BY cnt DESC")
    List<Object[]> countByDistrict();

    @Query("SELECT l.district, (CAST(COUNT(l) AS double) / MAX(l.area)) as density FROM Lighting l WHERE l.district != '미분류' GROUP BY l.district ORDER BY density DESC")
    List<Object[]> densityByDistrict();

    @Query("SELECT l.district, MAX(l.safetyScore) as score FROM Lighting l WHERE l.district != '미분류' GROUP BY l.district ORDER BY score DESC")
    List<Object[]> safetyScoreByDistrict();

    @Query("SELECT l.district, MAX(l.cctvCnt) as cnt FROM Lighting l WHERE l.district != '미분류' GROUP BY l.district ORDER BY cnt DESC")
    List<Object[]> cctvCountByDistrict();

    @Query("SELECT l.district, MAX(l.cctvDensity) as den FROM Lighting l WHERE l.district != '미분류' GROUP BY l.district ORDER BY den DESC")
    List<Object[]> cctvDensityByDistrict();
}
