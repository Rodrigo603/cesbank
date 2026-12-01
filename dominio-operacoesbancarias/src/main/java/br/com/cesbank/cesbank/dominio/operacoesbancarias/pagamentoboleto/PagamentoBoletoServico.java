package br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IAgendamentoPagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IOperacoesContaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;

public final class PagamentoBoletoServico {
    public record Previa(LocalDate dataLiquidacao, PagamentoBoleto.Valores valores) {
        public Previa {
            requireNonNull(dataLiquidacao);
            requireNonNull(valores);
        }
    }

    public sealed interface Confirmacao permits Liquidado, Programado {
    }

    public record Liquidado(PagamentoBoleto pagamento) implements Confirmacao {
        public Liquidado {
            requireNonNull(pagamento);
        }
    }

    public record Programado(String identificador, LocalDate dataExecucao) implements Confirmacao {
        public Programado {
            Validate.notBlank(identificador, "Informe o identificador do agendamento.");
            requireNonNull(dataExecucao);
        }
    }

    private final IBoletoRepositorio boletos;
    private final IPagamentoBoletoRepositorio pagamentos;
    private final IRejeicaoBoletoRepositorio rejeicoes;
    private final IRegistroCobrancaBoleto registro;
    private final IOperacoesContaBoleto contas;
    private final IAgendamentoPagamentoBoleto agendamentos;
    private final ITransacaoBoleto transacao;
    private final PoliticaLiquidacaoBoleto politica;

    public PagamentoBoletoServico(IBoletoRepositorio boletos, IPagamentoBoletoRepositorio pagamentos,
            IRejeicaoBoletoRepositorio rejeicoes, IRegistroCobrancaBoleto registro, IOperacoesContaBoleto contas,
            IAgendamentoPagamentoBoleto agendamentos, ITransacaoBoleto transacao, PoliticaLiquidacaoBoleto politica) {
        this.boletos = requireNonNull(boletos);
        this.pagamentos = requireNonNull(pagamentos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.registro = requireNonNull(registro);
        this.contas = requireNonNull(contas);
        this.agendamentos = requireNonNull(agendamentos);
        this.transacao = requireNonNull(transacao);
        this.politica = requireNonNull(politica);
    }

    public Previa consultarPrevia(BoletoIdentificador identificador, String cliente,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, Instant agora) {
        var boleto = boletos.buscarPorIdentificador(requireNonNull(identificador));
        validarSituacao(boleto, cliente, rejeicaoAceita);
        return calcularPrevia(boleto, politica.dataLiquidacao(agora));
    }

    public Confirmacao confirmar(UUID requisicao, BoletoIdentificador identificador, String cliente, String conta,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, Previa previaAceita, Instant agora) {
        requireNonNull(identificador);
        requireNonNull(requisicao);
        requireNonNull(previaAceita);
        var dataLiquidacao = politica.dataLiquidacao(agora);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            contas.validarTitularidade(cliente, conta);
            var rejeicao = validarSituacao(boleto, cliente, rejeicaoAceita);
            var previa = calcularPrevia(boleto, dataLiquidacao);
            Validate.validState(previa.equals(previaAceita), "A data ou o valor mudou. Confirme a nova prévia.");
            if (dataLiquidacao.isAfter(politica.dataLocal(agora))) {
                return programar(requisicao, identificador, cliente, conta, previa, rejeicaoAceita, agora);
            }
            var pagamento = new PagamentoBoletoIdentificador(UUID.randomUUID().toString());
            return new Liquidado(liquidar(pagamento, boleto, conta, previa, rejeicao));
        });
    }

    public Programado agendar(UUID requisicao, BoletoIdentificador identificador, String cliente, String conta,
            LocalDate solicitada, Instant agora) {
        requireNonNull(identificador);
        requireNonNull(requisicao);
        requireNonNull(solicitada);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            contas.validarTitularidade(cliente, conta);
            validarSituacao(boleto, cliente, Optional.empty());
            politica.validarAgendamento(solicitada, boleto.getVencimento(), agora);
            LocalDate efetiva = politica.primeiroDiaUtilEmOuApos(solicitada);
            LocalDate vencimentoUtil = politica.primeiroDiaUtilEmOuApos(boleto.getVencimento());
            politica.validarAgendamento(efetiva, vencimentoUtil, agora);
            var previa = calcularPrevia(boleto, efetiva);
            return programar(requisicao, identificador, cliente, conta, previa, Optional.empty(), agora);
        });
    }

    public void cancelar(String agendamento, String cliente) {
        agendamentos.cancelar(Validate.notBlank(agendamento, "Informe o agendamento."),
                Validate.notBlank(cliente, "Informe o cliente."));
    }

    /** Entrada do executor da F4, que valida a data e a situação da ocorrência. */
    public PagamentoBoleto executarAgendado(UUID referenciaOcorrencia, BoletoIdentificador identificador, String cliente,
            String conta, Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, BigDecimal valorAutorizado, Instant agora) {
        requireNonNull(identificador);
        requireNonNull(valorAutorizado);
        var pagamentoId = new PagamentoBoletoIdentificador(requireNonNull(referenciaOcorrencia).toString());
        LocalDate dataExecucao = politica.dataLocal(agora);
        return transacao.executar(() -> {
            var boleto = boletos.bloquearPorIdentificador(identificador);
            contas.validarTitularidade(cliente, conta);
            if (boleto.getPagamento().filter(pagamentoId::equals).isPresent()) {
                var anterior = pagamentos.buscarPorIdentificador(pagamentoId);
                Validate.validState(anterior.getContaPagadora().equals(conta)
                        && anterior.getValorPago().compareTo(valorAutorizado) == 0,
                        "Ocorrência reutilizada com dados diferentes.");
                return anterior;
            }
            Validate.validState(!pagamentos.existePorIdentificador(pagamentoId),
                    "A referência já pertence a outro pagamento.");
            var rejeicao = validarSituacao(boleto, cliente, rejeicaoAceita);
            var previa = calcularPrevia(boleto, dataExecucao);
            Validate.validState(previa.valores().total().compareTo(valorAutorizado) == 0,
                    "O valor previsto para a ocorrência mudou.");
            return liquidar(pagamentoId, boleto, conta, previa, rejeicao);
        });
    }

    private Programado programar(UUID requisicao, BoletoIdentificador identificador, String cliente, String conta,
            Previa previa, Optional<RejeicaoBoletoIdentificador> rejeicaoAceita, Instant solicitacao) {
        var data = previa.dataLiquidacao();
        String agendamento = agendamentos.agendar(requisicao, identificador, cliente, conta, data, previa.valores().total(),
                rejeicaoAceita, solicitacao);
        return new Programado(agendamento, data);
    }

    private Optional<RejeicaoBoleto> validarSituacao(Boleto boleto, String cliente,
            Optional<RejeicaoBoletoIdentificador> rejeicaoAceita) {
        Validate.notBlank(cliente, "Informe o cliente.");
        requireNonNull(rejeicaoAceita);
        var identificador = boleto.getIdentificador().orElseThrow();
        Validate.validState(boleto.getSituacao() != Boleto.Situacao.LIQUIDADO
                && !pagamentos.existePorBoleto(identificador), "BoletoJaLiquidado: o boleto já foi pago.");
        if (rejeicaoAceita.isPresent() || boleto.getRejeicao().isPresent()) {
            Validate.validState(rejeicaoAceita.isPresent() && rejeicaoAceita.equals(boleto.getRejeicao()),
                    "O boleto possui uma rejeição vigente.");
            registro.validarPagador(identificador, cliente);
            var rejeicao = rejeicoes.buscarPorIdentificador(rejeicaoAceita.orElseThrow());
            Validate.validState(rejeicao.getSituacao() == RejeicaoBoleto.Situacao.RECORRIDA,
                    "A rejeição não possui recurso apto para pagamento.");
            return Optional.of(rejeicao);
        }
        return Optional.empty();
    }

    private Previa calcularPrevia(Boleto boleto, LocalDate data) {
        var condicoes = registro.consultarCondicoes(boleto.getIdentificador().orElseThrow());
        return new Previa(data, condicoes.calcular(boleto, data, politica));
    }

    private PagamentoBoleto liquidar(PagamentoBoletoIdentificador pagamentoId, Boleto boleto, String conta, Previa previa,
            Optional<RejeicaoBoleto> rejeicao) {
        var pagamento = new PagamentoBoleto(pagamentoId,
                boleto.getIdentificador().orElseThrow(), conta, previa.valores(), previa.dataLiquidacao(),
                UUID.randomUUID().toString());
        contas.debitar(pagamento);
        pagamentos.incluir(pagamento);
        if (rejeicao.isPresent()) {
            var recorrida = rejeicao.orElseThrow();
            boleto.registrarLiquidacaoAposRecurso(pagamento, recorrida);
            recorrida.encerrarPorPagamento();
            rejeicoes.alterar(recorrida);
        } else {
            boleto.registrarLiquidacao(pagamento);
        }
        boletos.alterar(boleto);
        return pagamento;
    }
}
