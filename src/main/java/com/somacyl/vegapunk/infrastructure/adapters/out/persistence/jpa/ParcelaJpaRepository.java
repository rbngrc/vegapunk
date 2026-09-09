package com.somacyl.vegapunk.infrastructure.adapters.out.persistence.jpa;

import org.locationtech.jts.geom.Geometry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional; // Asegúrate de tener este import
import java.util.UUID;

@Repository
public interface ParcelaJpaRepository extends JpaRepository<ParcelaDbo, UUID> {

    @Query(value = "SELECT * FROM parcelas p WHERE ST_Intersects(p.geolocalizacion, ST_GeomFromText(:wkt, 4326))", nativeQuery = true)
    List<ParcelaDbo> buscarQueIntersectanNativo(@Param("wkt") String wkt);

    Optional<ParcelaDbo> findByReferenciaCatastral(String referenciaCatastral);
}