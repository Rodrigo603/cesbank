package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao;

import java.time.LocalDateTime;

/** Aviso recebido pelo cliente sobre as suas contestações (F012, RN012). */
public record NotificacaoCliente(String mensagem, LocalDateTime momento) {
}
