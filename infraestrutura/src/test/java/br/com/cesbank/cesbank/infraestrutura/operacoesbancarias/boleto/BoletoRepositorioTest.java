package br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.boleto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import br.com.cesbank.cesbank.aplicacao.operacoesbancarias.boleto.BoletoConsulta;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.Boleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.BoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.boleto.LinhaDigitavel;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.pagamentoboleto.PagamentoBoletoIdentificador;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoleto;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoIdentificador;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto.IPagamentoBoletoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto.PagamentoBoletoJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.pagamentoboleto.PagamentoBoletoRepositorio;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto.IRejeicaoBoletoRepositorioJpa;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.rejeicaoboleto.RejeicaoBoletoRepositorio;
import jakarta.persistence.EntityManager;

@DataJpaTest
class BoletoRepositorioTest {
    private static final String BARRAS = "00197164700000100000500940144816060680935031";
    private static final LocalDate VENCIMENTO = LocalDate.of(2026, 12, 1);
    private static final BigDecimal NOMINAL = new BigDecimal("100.00");

    @Autowired
    private IBoletoRepositorioJpa boletosJpa;
    @Autowired
    private IPagamentoBoletoRepositorioJpa pagamentosJpa;
    @Autowired
    private IRejeicaoBoletoRepositorioJpa rejeicoesJpa;
    @Autowired
    private EntityManager entidades;

    private BoletoRepositorio boletos;
    private PagamentoBoletoRepositorio pagamentos;
    private RejeicaoBoletoRepositorio rejeicoes;
    private BoletoIdentificador identificador;

    @BeforeEach
    void preparar() {
        boletos = new BoletoRepositorio(boletosJpa, rejeicoesJpa, pagamentosJpa);
        pagamentos = new PagamentoBoletoRepositorio(pagamentosJpa, boletosJpa);
        rejeicoes = new RejeicaoBoletoRepositorio(rejeicoesJpa);
        identificador = new BoletoIdentificador(UUID.randomUUID().toString());
        boletos.incluir(new Boleto(identificador, BARRAS, "Beneficiário", NOMINAL, VENCIMENTO));
    }

    @Test
    void recarregaPagamentoERecursoAssociadosAoBoleto() {
        var boleto = boletos.bloquearPorIdentificador(identificador);
        var rejeicaoId = new RejeicaoBoletoIdentificador(UUID.randomUUID().toString());
        var rejeicao = new RejeicaoBoleto(rejeicaoId, "Título não reconhecido", VENCIMENTO.minusDays(2), VENCIMENTO);
        var recurso = new RejeicaoBoleto.RecursoBeneficiario("Compra comprovada", List.of("anexo-2", "anexo-1"),
                VENCIMENTO.minusDays(1));
        rejeicao.registrarRecurso(recurso);
        boleto.rejeitar(rejeicaoId);
        rejeicoes.incluir(rejeicao);
        boletos.alterar(boleto);

        var pagamento = pagamentos.incluir(criarPagamento());
        boleto.registrarLiquidacaoAposRecurso(pagamento, rejeicao);
        rejeicao.encerrarPorPagamento();
        rejeicoes.alterar(rejeicao);
        boletos.alterar(boleto);

        entidades.flush();
        entidades.clear();

        var restaurado = boletos.buscarPorLinhaDigitavel(new LinhaDigitavel(BARRAS));
        assertEquals(Boleto.Situacao.LIQUIDADO, restaurado.getSituacao());
        assertEquals(pagamento.getIdentificador(), restaurado.getPagamento());
        assertTrue(boletosJpa.buscarChave(identificador.toString()).orElseThrow() > 0);
        assertTrue(rejeicoesJpa.buscarChave(rejeicaoId.toString()).orElseThrow() > 0);
        assertTrue(pagamentosJpa.buscarChave(pagamento.getIdentificador().orElseThrow().toString()).orElseThrow() > 0);
        assertEquals(pagamento.getIdentificador(),
                pagamentos.buscarPorIdentificador(pagamento.getIdentificador().orElseThrow()).getIdentificador());
        var rejeicaoRestaurada = rejeicoes.buscarPorIdentificador(rejeicaoId);
        assertEquals(RejeicaoBoleto.Situacao.ENCERRADA_POR_PAGAMENTO, rejeicaoRestaurada.getSituacao());
        assertEquals(recurso, rejeicaoRestaurada.getRecurso().orElseThrow());
    }

    @Test
    void bancoRecusaDoisPagamentosDoMesmoBoleto() {
        pagamentos.incluir(criarPagamento());
        pagamentosJpa.flush();

        assertThrows(DataIntegrityViolationException.class, () -> {
            var segundo = criarPagamento();
            pagamentosJpa.saveAndFlush(new PagamentoBoletoJpa(null, segundo,
                    boletosJpa.findByIdentificador(identificador.toString()).orElseThrow()));
        });
    }

    @Test
    void pesquisaD5DevolveSomenteTitulosVinculadosEPendentes() {
        var repositorio = new BoletoAplicacaoRepositorio(boletosJpa);
        var consulta = new BoletoConsulta(Optional.empty(), Optional.empty(), Optional.empty(), Optional.of(1));
        var inexistente = new BoletoIdentificador(UUID.randomUUID().toString());

        assertEquals(0, repositorio.pesquisar(consulta.paraVinculados(List.of(inexistente))).getTotal());
        var vinculados = consulta.paraVinculados(List.of(identificador));
        var resultado = repositorio.pesquisar(vinculados);
        assertEquals(1, resultado.getTotal());
        assertEquals(identificador.toString(), resultado.getProjecoes().getFirst().identificador());
        assertEquals("EM_ABERTO", resultado.getProjecoes().getFirst().situacao());

        pagamentos.incluir(criarPagamento());
        assertEquals(0, repositorio.pesquisar(vinculados).getTotal());
    }

    @Test
    void aFachadaTransacionalUsaATransacaoExistente() {
        var transacao = new TransacaoBoleto();
        assertEquals("em transação", transacao.executar(() -> "em transação"));
    }

    private PagamentoBoleto criarPagamento() {
        var zero = BigDecimal.ZERO;
        return new PagamentoBoleto(new PagamentoBoletoIdentificador(UUID.randomUUID().toString()), identificador,
                "conta", new PagamentoBoleto.Valores(NOMINAL, zero, zero, zero), VENCIMENTO, UUID.randomUUID().toString());
    }
}
