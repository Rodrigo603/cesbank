package br.com.cesbank.cesbank.ui.backend.operacoesbancarias.boleto;

import static java.util.Objects.requireNonNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

import org.apache.commons.lang3.Validate;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoAplicacaoServico;
import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoProjecao;
import br.com.cesbank.cesbank.dominio.agendamentos.agendamento.spi.ICalendarioBancario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.IRegistroCobrancaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.spi.ITransacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancariaIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IClienteOperacoesConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.IContaBancariaRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.ComprovanteBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto.Valores;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Liquidado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Previa;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoServico.Programado;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PoliticaLiquidacaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IAgendamentoPagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IOperacoesContaBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.spi.IPagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto.RecursoBeneficiario;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoServico;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IAvisoRejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.spi.IRejeicaoBoletoRepositorio;
import dev.sauloaraujo.d5.framework.dominio.spi.ISegurancaServico;
import dev.sauloaraujo.d5.framework.ui.Backend;

@RestController
@RequestMapping(Backend.PREFIXO + "operacoesbancarias/boleto")
public class BoletoControlador {
    public record PreviaRecurso(LocalDate dataLiquidacao, String nominal, String multa, String juros, String desconto,
            String total) {
        static PreviaRecurso de(Previa previa) {
            Valores valores = previa.valores();
            return new PreviaRecurso(previa.dataLiquidacao(), valores.nominal().toPlainString(),
                    valores.multa().toPlainString(), valores.juros().toPlainString(), valores.desconto().toPlainString(),
                    valores.total().toPlainString());
        }

        Previa paraDominio() {
            var valores = new Valores(valorMonetario(nominal), valorMonetario(multa),
                    valorMonetario(juros), valorMonetario(desconto));
            Validate.isTrue(valores.total().equals(valorMonetario(total)), "O total informado na prévia é inválido.");
            return new Previa(dataLiquidacao, valores);
        }

        private static BigDecimal valorMonetario(String valor) {
            Validate.matchesPattern(requireNonNull(valor), "[0-9]{1,15}\\.[0-9]{2}", "Valor monetário inválido.");
            return new BigDecimal(valor);
        }
    }

    public record ConfirmacaoRequisicao(UUID requisicao, String conta, PreviaRecurso previa, @Nullable String rejeicao) {
    }

    public record AgendamentoRequisicao(UUID requisicao, String conta, LocalDate dataExecucao) {
    }

    public record MotivoRequisicao(String motivo) {
    }

    public record RecursoRequisicao(String justificativa, List<String> anexos) {
    }

    public record ConfirmacaoRecurso(String situacao, LocalDate data, @Nullable String agendamento) {
    }

    public record ComprovanteRecurso(String codigoAutenticacao, String linhaDigitavel, String valorNominal,
            String multa, String juros, String desconto, String valorPago, LocalDate dataLiquidacao) {
        static ComprovanteRecurso de(ComprovanteBoleto comprovante) {
            return new ComprovanteRecurso(comprovante.codigoAutenticacao(), comprovante.linhaDigitavel(),
                    comprovante.valorNominal().toPlainString(), comprovante.multa().toPlainString(),
                    comprovante.juros().toPlainString(), comprovante.desconto().toPlainString(),
                    comprovante.valorPago().toPlainString(), comprovante.dataLiquidacao());
        }
    }

    private final IBoletoRepositorio boletos;
    private final IPagamentoBoletoRepositorio pagamentos;
    private final IRejeicaoBoletoRepositorio rejeicoes;
    private final ITransacaoBoleto transacao;
    private final ISegurancaServico seguranca;
    private final ObjectProvider<IClienteOperacoesConsulta> identidade;
    private final IContaBancariaRepositorio contasBancarias;
    private final ObjectProvider<IRegistroCobrancaBoleto> registros;
    private final ObjectProvider<IOperacoesContaBoleto> contas;
    private final ObjectProvider<IAgendamentoPagamentoBoleto> agendamentos;
    private final ObjectProvider<IAvisoRejeicaoBoleto> avisos;
    private final BoletoAplicacaoServico aplicacao;
    private final PoliticaLiquidacaoBoleto politica;
    private final int prazoRecursoDias;

    public BoletoControlador(IBoletoRepositorio boletos, IPagamentoBoletoRepositorio pagamentos,
            IRejeicaoBoletoRepositorio rejeicoes, ITransacaoBoleto transacao, ISegurancaServico seguranca,
            ObjectProvider<IClienteOperacoesConsulta> identidade, IContaBancariaRepositorio contasBancarias,
            ObjectProvider<ICalendarioBancario> calendarios,
            ObjectProvider<IRegistroCobrancaBoleto> registros, ObjectProvider<IOperacoesContaBoleto> contas,
            ObjectProvider<IAgendamentoPagamentoBoleto> agendamentos, ObjectProvider<IAvisoRejeicaoBoleto> avisos,
            @Value("${cesbank.boleto.prazo-recurso-dias:0}") int prazoRecursoDias) {
        this.boletos = requireNonNull(boletos);
        this.pagamentos = requireNonNull(pagamentos);
        this.rejeicoes = requireNonNull(rejeicoes);
        this.transacao = requireNonNull(transacao);
        this.seguranca = requireNonNull(seguranca);
        this.identidade = requireNonNull(identidade);
        this.contasBancarias = requireNonNull(contasBancarias);
        this.politica = Optional.ofNullable(calendarios.getIfAvailable())
                .map(calendario -> new PoliticaLiquidacaoBoleto(calendario::diaUtil))
                .orElseGet(PoliticaLiquidacaoBoleto::new);
        this.registros = requireNonNull(registros);
        this.contas = requireNonNull(contas);
        this.agendamentos = requireNonNull(agendamentos);
        this.avisos = requireNonNull(avisos);
        this.aplicacao = new BoletoAplicacaoServico(boletos, pagamentos, rejeicoes);
        this.prazoRecursoDias = prazoRecursoDias;
    }

    @GetMapping("/pesquisa")
    public List<BoletoProjecao> pesquisar() {
        var cliente = clienteAutenticado();
        return aplicacao.listar(registro(), cliente);
    }

    @GetMapping("/consulta")
    public BoletoProjecao consultar(@RequestParam String codigo) {
        seguranca.getUsuario();
        return aplicacao.consultar(codigo);
    }

    @GetMapping("/{identificador}/confirmacao")
    public PreviaRecurso consultarPrevia(@PathVariable BoletoIdentificador identificador,
            @RequestParam(required = false) @Nullable String rejeicao) {
        String cliente = clienteAutenticado();
        var previa = pagamentoServico().consultarPrevia(identificador, cliente, rejeicaoAceita(rejeicao), Instant.now());
        return PreviaRecurso.de(previa);
    }

    @PostMapping("/{identificador}/confirmar")
    public ConfirmacaoRecurso confirmar(@PathVariable BoletoIdentificador identificador,
            @RequestBody ConfirmacaoRequisicao requisicao) {
        String cliente = clienteAutenticado();
        var resultado = pagamentoServico().confirmar(requisicao.requisicao(), identificador, cliente, requisicao.conta(),
                rejeicaoAceita(requisicao.rejeicao()), requisicao.previa().paraDominio(), Instant.now());
        return switch (resultado) {
            case Liquidado liquidado -> new ConfirmacaoRecurso("LIQUIDADO", liquidado.pagamento().getDataLiquidacao(), null);
            case Programado programado -> programado(programado);
        };
    }

    @PostMapping("/{identificador}/agendar")
    public ConfirmacaoRecurso agendar(@PathVariable BoletoIdentificador identificador,
            @RequestBody AgendamentoRequisicao requisicao) {
        String cliente = clienteAutenticado();
        return programado(pagamentoServico().agendar(requisicao.requisicao(), identificador, cliente, requisicao.conta(),
                requisicao.dataExecucao(), Instant.now()));
    }

    @PostMapping("/agendamento/{identificador}/cancelar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelar(@PathVariable String identificador) {
        String cliente = clienteAutenticado();
        obter(agendamentos, "agendamento").cancelar(identificador, cliente);
    }

    @GetMapping("/{identificador}/comprovante")
    public ComprovanteRecurso comprovante(@PathVariable BoletoIdentificador identificador) {
        String cliente = clienteAutenticado();
        return ComprovanteRecurso.de(
                aplicacao.emitirComprovante(identificador, cliente, operacoesConta()));
    }

    @GetMapping("/{identificador}/interposicao")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void autorizarInterposicao(@PathVariable BoletoIdentificador identificador) {
        String beneficiario = clienteAutenticado();
        registro().validarBeneficiario(identificador, beneficiario);
        boletos.buscarPorIdentificador(identificador);
    }

    @PostMapping("/{identificador}/rejeitar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void rejeitar(@PathVariable BoletoIdentificador identificador, @RequestBody MotivoRequisicao requisicao) {
        String cliente = clienteAutenticado();
        if (prazoRecursoDias < 1) {
            throw new IntegracaoIndisponivel("A política de prazo para recursos de boleto ainda não foi configurada.");
        }
        LocalDate hoje = politica.dataLocal(Instant.now());
        rejeicaoServico().rejeitar(identificador, cliente, requisicao.motivo(), hoje, hoje.plusDays(prazoRecursoDias));
    }

    @GetMapping("/{identificador}/recurso")
    public RecursoBeneficiario consultarRecurso(@PathVariable BoletoIdentificador identificador) {
        String cliente = clienteAutenticado();
        return rejeicaoServico().consultarEvidencias(identificador, cliente);
    }

    @PostMapping("/{identificador}/recorrer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void recorrer(@PathVariable BoletoIdentificador identificador, @RequestBody RecursoRequisicao requisicao) {
        String beneficiario = clienteAutenticado();
        var recurso = new RecursoBeneficiario(requisicao.justificativa(), requisicao.anexos(),
                politica.dataLocal(Instant.now()));
        rejeicaoServico().recorrer(identificador, beneficiario, recurso);
    }

    @PostMapping("/{identificador}/manter")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void manter(@PathVariable BoletoIdentificador identificador) {
        String cliente = clienteAutenticado();
        rejeicaoServico().manter(identificador, cliente);
    }

    @ExceptionHandler(IntegracaoIndisponivel.class)
    ResponseEntity<Map<String, String>> integracaoIndisponivel(IntegracaoIndisponivel erro) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("mensagem", requireNonNull(erro.getMessage())));
    }

    private PagamentoBoletoServico pagamentoServico() {
        IRegistroCobrancaBoleto registro = registro();
        IAgendamentoPagamentoBoleto agendamento = new IAgendamentoPagamentoBoleto() {
            @Override
            public String agendar(UUID requisicao, BoletoIdentificador boleto, String cliente, String identificadorConta,
                    LocalDate dataExecucao, BigDecimal valor, Optional<RejeicaoBoletoIdentificador> rejeicaoAceita,
                    Instant solicitacao) {
                return obter(agendamentos, "agendamento")
                        .agendar(requisicao, boleto, cliente, identificadorConta, dataExecucao, valor, rejeicaoAceita,
                                solicitacao);
            }

            @Override
            public void cancelar(String identificador, String cliente) {
                obter(agendamentos, "agendamento").cancelar(identificador, cliente);
            }
        };
        return new PagamentoBoletoServico(boletos, pagamentos, rejeicoes, registro, operacoesConta(), agendamento,
                transacao, politica);
    }

    private IOperacoesContaBoleto operacoesConta() {
        return new IOperacoesContaBoleto() {
            @Override
            public void validarTitularidade(String cliente, String identificador) {
                var conta = contasBancarias.buscarPorIdentificador(new ContaBancariaIdentificador(identificador));
                if (!conta.getCliente().equals(cliente)) {
                    throw new NoSuchElementException("Conta pagadora não encontrada.");
                }
            }

            @Override
            public void debitar(PagamentoBoleto pagamento) {
                obter(contas, "débito e lançamento de boleto").debitar(pagamento);
            }
        };
    }

    private String clienteAutenticado() {
        seguranca.getUsuario();
        return obter(identidade, "associação usuário e cliente").clienteAutenticado();
    }

    private RejeicaoBoletoServico rejeicaoServico() {
        return new RejeicaoBoletoServico(boletos, rejeicoes, registro(),
                (boleto, rejeicao) -> obter(avisos, "notificações").registrarAvisoAoBeneficiario(boleto, rejeicao),
                transacao);
    }

    private IRegistroCobrancaBoleto registro() {
        return obter(registros, "registro de cobrança");
    }

    private static ConfirmacaoRecurso programado(Programado programado) {
        return new ConfirmacaoRecurso("PROGRAMADO", programado.dataExecucao(), programado.identificador());
    }

    private static Optional<RejeicaoBoletoIdentificador> rejeicaoAceita(@Nullable String identificador) {
        return Optional.ofNullable(identificador).map(RejeicaoBoletoIdentificador::new);
    }

    private static <T> T obter(ObjectProvider<T> dependencia, String nome) {
        return Optional.ofNullable(dependencia.getIfAvailable())
                .orElseThrow(() -> new IntegracaoIndisponivel("Integração de " + nome + " indisponível para boletos."));
    }

    private static final class IntegracaoIndisponivel extends RuntimeException {
        IntegracaoIndisponivel(String mensagem) {
            super(mensagem);
        }
    }
}
