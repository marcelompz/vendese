//    vendese - Touch Friendly Point Of Sale
//
//    This file is part of vendese (GPLv3). See LICENSE.md.
package com.openbravo.data.loader;

/**
 * Contexto de arrendatario (tenant) para despliegues multi-tenant (SaaS).
 *
 * <p>Almacena el {@code tenant_id} actual en un {@link ThreadLocal} para que
 * las camadas de acceso a datos puedan filtrar consultas por arrendatario sin
 * tener que pasar el identificador de forma explícita en cada llamada.</p>
 *
 * <p>El contexto se establece al iniciar una sesi&oacute;n de usuario y se
 * limpia al finalizarla. Nunca se persiste en la base de datos: s&oacute;
 * vive en memoria durante el hilo de ejecuci&oacute;n.</p>
 */
public final class TenantContext {

    private static final ThreadLocal<String> current = new ThreadLocal<String>();

    private TenantContext() {
    }

    /**
     * Establece el tenant_id para el hilo actual.
     *
     * @param tenantId identificador del arrendatario, o {@code null} para modo
     *                 terminal \u00fanico (sin aislamiento por tenant)
     */
    public static void setTenantId(String tenantId) {
        current.set(tenantId);
    }

    /**
     * Devuelve el tenant_id del hilo actual, o {@code null} si no hay tenant
     * activo (modo terminal \u00fanico).
     *
     * @return tenant_id actual o {@code null}
     */
    public static String getTenantId() {
        return current.get();
    }

    /**
     * Limpia el tenant_id del hilo actual. Debe llamarse al finalizar la
     * sesi\u00f3n para evitar fugas entre hilos reutilizados (pools de hilos).
     */
    public static void clear() {
        current.remove();
    }

    /**
     * Devuelve {@code true} si hay un tenant activo (modo multi-tenant).
     *
     * @return {@code true} si getTenantId() != null
     */
    public static boolean isMultiTenant() {
        return current.get() != null;
    }
}
