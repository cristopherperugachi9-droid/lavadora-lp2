package edu.uio.cine.lavadora.model;

/** Los dos únicos estados de un turno (los mismos del CHECK ck_turno_estado de bd.sql). */
public enum EstadoTurno {
    EN_PROCESO,
    TERMINADO
}
