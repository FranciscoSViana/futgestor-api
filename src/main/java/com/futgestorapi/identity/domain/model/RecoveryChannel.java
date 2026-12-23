package com.futgestorapi.identity.domain.model;

/**
 * Por onde o link de redefinição chega à pessoa. MANUAL = nada é enviado: o gestor recebe o link e o repassa.
 * Canais novos entram aqui e ganham um adaptador de saída (RecoveryDeliveryPort); o resto do fluxo não muda.
 */
public enum RecoveryChannel {
    MANUAL,
    EMAIL,
    WHATSAPP,
    TELEGRAM
}
