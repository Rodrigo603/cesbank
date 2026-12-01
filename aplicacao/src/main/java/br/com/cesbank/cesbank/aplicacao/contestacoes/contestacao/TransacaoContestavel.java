package br.com.cesbank.cesbank.aplicacao.contestacoes.contestacao;

import org.jspecify.annotations.Nullable;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.ObjetoContestado;

/** Transação que o cliente pode contestar, com o protocolo da ocorrência que já está em aberto, se houver. */
public record TransacaoContestavel(ObjetoContestado objeto, @Nullable String protocoloEmAberto) {
}
