//package com.somacyl.vegapunk.infrastructure.adapters.in.web;
//
//import com.somacyl.vegapunk.application.parcela.CatastroService;
//import es.catastro.ws.DatosNRC;
//import lombok.RequiredArgsConstructor;
//import org.springframework.http.HttpStatus;
//import org.springframework.http.ResponseEntity;
//import org.springframework.web.bind.annotation.*;
//
//import java.util.Map;
//
//@RestController
//@RequestMapping("/api/v1/parcela")
//@RequiredArgsConstructor
//public class CatastroController {
//
//    private final CatastroService catastroService;
//
//    @GetMapping("/catastro")
//    public ResponseEntity<?> getDatosCatastro(@RequestParam String referencia) {
//        DatosNRC datos = catastroService.consultarPorReferencia(referencia);
//
//        if (datos == null) {
//            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
//                    .body(Map.of("error", "No se pudo obtener información del Catastro"));
//        }
//
//        return ResponseEntity.ok(datos);
//    }
//}
