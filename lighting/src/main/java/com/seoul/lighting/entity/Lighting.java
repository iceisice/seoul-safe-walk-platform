package com.seoul.lighting.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "LIGHTING")
public class Lighting {

    @Id
    private String mgrnu;          // 관리번호 (Primary Key)

    private String esbYmd;        // 설치일자
    private String mngAgen;       // 관리기관
    private String district;      // 자치구 (예: 강남구, 서초구)
    
    private Double xce;           // 원본 X 좌표 (중부원점)
    private Double yce;           // 원본 Y 좌표 (중부원점)
    
    private Double lat;           // 변환된 위도 (WGS84)
    private Double lon;           // 변환된 경도 (WGS84)
    
    private Double area;          // 자치구 면적 (km2)
    private Double cctvCnt;       // CCTV 개수
    private Double cctvDensity;   // CCTV 밀도 (개/km2)
    private Double safetyScore;   // 최종 안전 점수

    // 기본 생성자 (JPA 필수)
    public Lighting() {}

    // 주요 데이터를 받는 생성자
    public Lighting(String mgrnu, String esbYmd, String mngAgen, String district, Double xce, Double yce, Double area, Double cctvCnt, Double cctvDensity, Double safetyScore) {
        this.mgrnu = mgrnu;
        this.esbYmd = esbYmd;
        this.mngAgen = mngAgen;
        this.district = district;
        this.xce = xce;
        this.yce = yce;
        this.area = area;
        this.cctvCnt = cctvCnt;
        this.cctvDensity = cctvDensity;
        this.safetyScore = safetyScore;
    }

    // Getter & Setter 추가
    public String getMgrnu() { return mgrnu; }
    public void setMgrnu(String mgrnu) { this.mgrnu = mgrnu; }
    public String getEsbYmd() { return esbYmd; }
    public void setEsbYmd(String esbYmd) { this.esbYmd = esbYmd; }
    public String getMngAgen() { return mngAgen; }
    public void setMngAgen(String mngAgen) { this.mngAgen = mngAgen; }
    public String getDistrict() { return district; }
    public void setDistrict(String district) { this.district = district; }
    public Double getXce() { return xce; }
    public void setXce(Double xce) { this.xce = xce; }
    public Double getYce() { return yce; }
    public void setYce(Double yce) { this.yce = yce; }
    public Double getLat() { return lat; }
    public void setLat(Double lat) { this.lat = lat; }
    public Double getLon() { return lon; }
    public void setLon(Double lon) { this.lon = lon; }
    public Double getArea() { return area; }
    public void setArea(Double area) { this.area = area; }
    public Double getCctvCnt() { return cctvCnt; }
    public void setCctvCnt(Double cctvCnt) { this.cctvCnt = cctvCnt; }
    public Double getCctvDensity() { return cctvDensity; }
    public void setCctvDensity(Double cctvDensity) { this.cctvDensity = cctvDensity; }
    public Double getSafetyScore() { return safetyScore; }
    public void setSafetyScore(Double safetyScore) { this.safetyScore = safetyScore; }
}
