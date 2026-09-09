package com.somacyl.vegapunk.infrastructure.adapters.in.web;

import com.somacyl.vegapunk.application.parcela.UbicacionService;
import com.somacyl.vegapunk.application.parcela.dto.MunicipioDTO;
import com.somacyl.vegapunk.application.parcela.dto.ProvinciaDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/ubicaciones")
@RequiredArgsConstructor
public class UbicacionController {

    private final UbicacionService ubicacionService;

    @GetMapping("/provincias")
    public ResponseEntity<List<ProvinciaDTO>> getProvincias() {
        return ResponseEntity.ok(ubicacionService.obtenerProvincias());
    }

    @GetMapping("/municipios")
    public ResponseEntity<List<MunicipioDTO>> getMunicipios(@RequestParam String provincia) {
        return ResponseEntity.ok(ubicacionService.obtenerMunicipiosPorProvincia(provincia));
    }
}