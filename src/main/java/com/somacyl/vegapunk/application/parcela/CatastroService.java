//package com.somacyl.vegapunk.application.parcela;
//
//import es.catastro.ws.OVCCallejero;
//import es.catastro.ws.OVCCallejeroSoap;
//import es.catastro.ws.DatosNRC;
//import lombok.extern.slf4j.Slf4j;
//import org.springframework.stereotype.Service;
//
//@Slf4j
//@Service
//public class CatastroService {
//
//    public DatosNRC consultarPorReferencia(String referenciaCatastral) {
//        try {
//            OVCCallejero service = new OVCCallejero();
//            OVCCallejeroSoap port = service.getOVCCallejeroSoap();
//
//            // Este método consulta usando la referencia catastral
//            return port.consultaReferenciaCatastral(referenciaCatastral);
//        } catch (Exception e) {
//            log.error("Error consultando el Catastro: {}", e.getMessage());
//            return null;
//        }
//    }
//}
