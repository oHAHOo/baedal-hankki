package com.example.baedalhankki.restaurant.repository;

import com.example.baedalhankki.location.entity.GeoPoint;
import com.example.baedalhankki.restaurant.dto.NearbyRestaurantResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class NearbyRestaurantRepository {
    private static final double BOUNDARY_TOLERANCE_METERS = 0.001;
    private final NamedParameterJdbcTemplate jdbc;

    public List<NearbyRestaurantResponseDto> search(GeoPoint center, double radiusKm, int page, int size) {
        var bounds = center.bounds(radiusKm + BOUNDARY_TOLERANCE_METERS / 1000);
        String longitudeCondition = bounds.allLongitudes() ? "1 = 1"
                : bounds.crossesDateLine() ? "(r.longitude >= :minLongitude or r.longitude <= :maxLongitude)"
                : "r.longitude between :minLongitude and :maxLongitude";
        String sql = """
                select nearby.id, nearby.name, nearby.address, nearby.delivery_fee, nearby.distance_meters
                from (
                    select r.id, r.name, r.address, r.delivery_fee,
                        :earthDiameterMeters * asin(sqrt(least(1.0, greatest(0.0,
                            power(sin(radians(r.latitude - :latitude) / 2), 2)
                            + cos(radians(:latitude)) * cos(radians(r.latitude))
                            * power(sin(radians(r.longitude - :longitude) / 2), 2)
                        )))) as distance_meters
                    from restaurant r
                    where r.address is not null and r.latitude is not null and r.longitude is not null
                        and r.latitude between :minLatitude and :maxLatitude
                        and %s
                ) nearby
                where nearby.distance_meters <= :radiusMeters
                order by nearby.distance_meters asc, nearby.id asc
                limit :fetchSize offset :offset
                """.formatted(longitudeCondition);
        var parameters = new MapSqlParameterSource()
                .addValue("earthDiameterMeters", GeoPoint.EARTH_RADIUS_KM * 2000)
                .addValue("latitude", center.latitude()).addValue("longitude", center.longitude())
                .addValue("minLatitude", bounds.minLatitude()).addValue("maxLatitude", bounds.maxLatitude())
                .addValue("minLongitude", bounds.minLongitude()).addValue("maxLongitude", bounds.maxLongitude())
                .addValue("radiusMeters", radiusKm * 1000 + BOUNDARY_TOLERANCE_METERS)
                .addValue("fetchSize", size + 1).addValue("offset", (long) page * size);
        return jdbc.query(sql, parameters, (row, index) -> new NearbyRestaurantResponseDto(row.getLong("id"),
                row.getString("name"), row.getString("address"), row.getInt("delivery_fee"),
                (int) Math.round(row.getDouble("distance_meters"))));
    }
}
