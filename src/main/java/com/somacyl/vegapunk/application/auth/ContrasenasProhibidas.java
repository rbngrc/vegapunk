package com.somacyl.vegapunk.application.auth;

/**
 * Contrasenas de valores por defecto o predecibles que se rechazan en el
 * bootstrap. No hay ninguna credencial hardcodeada en el proyecto: esta lista
 * solo sirve para negar las mas obvias si alguien las teclea.
 */
final class ContrasenasProhibidas {

    private static final String[] PROHIBIDAS = {
            "password", "contrasena", "cambiar", "12345678", "123456789",
            "adminadmin", "vegapunk", "franky", "robin", "egghead",
            "qwertyui", "changeme", "passw0rd"
    };

    private ContrasenasProhibidas() {
    }

    static boolean esProhibida(String password) {
        if (password == null) {
            return true;
        }
        String normalizada = password.trim().toLowerCase();
        for (String prohibida : PROHIBIDAS) {
            if (prohibida.equals(normalizada)) {
                return true;
            }
        }
        return false;
    }
}
