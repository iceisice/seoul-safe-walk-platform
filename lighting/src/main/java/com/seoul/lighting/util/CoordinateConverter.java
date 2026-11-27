package com.seoul.lighting.util;

import org.locationtech.proj4j.*;

public class CoordinateConverter {

    private static final CoordinateTransform transform;

    static {
        CRSFactory crsFactory = new CRSFactory();
        
        // EPSG:2093 (Korean 1985 / Modified Transverse Mercator)
        // 외부 파일을 찾지 못하는 에러를 방지하기 위해 파라미터를 직접 정의합니다.
        String epsg2093Params = "+proj=tmerc +lat_0=38 +lon_0=127 +k=1 +x_0=200000 +y_0=500000 +ellps=bessel +units=m +no_defs";
        CoordinateReferenceSystem srcCrs = crsFactory.createFromParameters("EPSG:2093", epsg2093Params);
        
        // EPSG:4326 (WGS84)
        String epsg4326Params = "+proj=longlat +datum=WGS84 +no_defs";
        CoordinateReferenceSystem destCrs = crsFactory.createFromParameters("EPSG:4326", epsg4326Params);

        CoordinateTransformFactory ctFactory = new CoordinateTransformFactory();
        transform = ctFactory.createTransform(srcCrs, destCrs);
    }

    public static double[] convert(double x, double y) {
        ProjCoordinate srcCoord = new ProjCoordinate(x, y);
        ProjCoordinate destCoord = new ProjCoordinate();
        
        transform.transform(srcCoord, destCoord);
        
        // [위도(lat), 경도(lon)] 반환
        return new double[]{destCoord.y, destCoord.x};
    }
}
