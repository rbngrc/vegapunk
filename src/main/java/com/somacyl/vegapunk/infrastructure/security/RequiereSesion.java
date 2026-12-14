package com.somacyl.vegapunk.infrastructure.security;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marca un controlador o un metodo como protegido: exige una sesion valida.
 *
 * El {@link SesionInterceptor} responde 401 si no la hay. Es una barrera
 * cerrada por defecto: cualquier endpoint nuevo bajo un prefijo protegido
 * queda cubierto aunque olvide la anotacion (ver {@code prefijosProtegidos}).
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface RequiereSesion {
}
