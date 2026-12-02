package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;
import static br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.ExecucaoBoletoAgendado.PREFIXO_DESTINO;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Component;

import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoIdentificador;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.AgendamentoServico;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.Frequencia;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.PedidoAgendamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.TipoPagamento;
import br.com.cesbank.cesbank.dominio.agendamentos.ocorrenciaexecucao.spi.IOcorrenciaExecucaoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IAgendamentoPagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;

@Component
public class AgendamentoBoletoIntegracao implements IAgendamentoPagamentoBoleto {
    private final AgendamentoServico agendamentos;
    private final IOcorrenciaExecucaoRepositorio ocorrencias;

    public AgendamentoBoletoIntegracao(AgendamentoServico agendamentos, IOcorrenciaExecucaoRepositorio ocorrencias) {
        this.agendamentos = requireNonNull(agendamentos);
        this.ocorrencias = requireNonNull(ocorrencias);
    }

    @Override
    public String agendar(UUID requisicao, BoletoIdentificador boleto, String cliente, String conta, LocalDate dataExecucao,
            BigDecimal valor, Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, Instant solicitacao) {
        String destino = PREFIXO_DESTINO + boleto + rejeicaoAceita.map(id -> ":" + id).orElse("");
        var pedido = new PedidoAgendamento(requisicao.toString(), conta, TipoPagamento.BOLETO, destino, valor, dataExecucao,
                Frequencia.AVULSA, Optional.empty(), Optional.empty(), false);
        var salvo = agendamentos.programar(pedido, solicitacao);
        AgendamentoServico.exigirProprio(salvo, cliente);
        return salvo.getIdentificador().orElseThrow().toString();
    }

    @Override
    public void cancelar(String identificador, String cliente) {
        var id = new AgendamentoIdentificador(identificador);
        AgendamentoServico.exigirProprio(agendamentos.buscar(id), cliente);
        var itens = ocorrencias.daSerie(id);
        if (itens.size() != 1) {
            throw new NoSuchElementException("Agendamento de boleto inexistente.");
        }
        var ocorrencia = ocorrencias.buscarPorIdentificador(itens.getFirst());
        var pagamento = ocorrencia.getPagamento();
        if (pagamento.tipo() != TipoPagamento.BOLETO || !pagamento.destino().startsWith(PREFIXO_DESTINO)) {
            throw new NoSuchElementException("Agendamento de boleto inexistente.");
        }
        agendamentos.cancelar(id, itens.getFirst(), Instant.now());
    }
}
