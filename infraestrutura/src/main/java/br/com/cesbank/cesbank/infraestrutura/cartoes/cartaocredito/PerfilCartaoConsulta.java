package br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.NoSuchElementException;

import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.PoliticaCartao.Perfil;
import br.com.cesbank.cesbank.dominio.cartoes.cartaocredito.spi.IPerfilCartaoConsulta;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.Cpf;
import br.com.cesbank.cesbank.dominio.cadastro.cliente.spi.IClienteRepositorio;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.ContaBancaria;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.lancamentoconta.NaturezaLancamento;
import br.com.cesbank.cesbank.infraestrutura.operacoesbancarias.contabancaria.ContaBancariaJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.apache.commons.lang3.Validate;

public final class PerfilCartaoConsulta implements IPerfilCartaoConsulta {
    private static final int DIAS = 30;
    public record Movimento(NaturezaLancamento natureza, BigDecimal valor, Instant instante) {}

    private final EntityManager entidades;
    private final IClienteRepositorio clientes;

    public PerfilCartaoConsulta(EntityManager entidades, IClienteRepositorio clientes) {
        this.entidades = entidades;
        this.clientes = clientes;
    }

    @Override
    public List<Conta> listarContas(String titular) {
        return entidades.createQuery("""
                select c from ContaBancariaJpa c where (c.cliente = :titular or exists (select t.cliente from c.titulares t where t.cliente=:titular))
                    and c.ativa = true and c.moeda = 'BRL' order by c.identificador
                """, ContaBancariaJpa.class).setParameter("titular", titular).getResultList().stream()
                .map(ContaBancariaJpa::paraDominio)
                .map(c -> new Conta(c.getIdentificador().orElseThrow().toString(), c.getDadosBancarios().numero()))
                .toList();
    }

    @Override
    public void bloquearConta(String titular, String conta) {
        buscarConta(titular, conta, LockModeType.PESSIMISTIC_WRITE);
    }

    @Override
    public Perfil consultar(String titular, String conta, ZonedDateTime agora) {
        var contaBancaria = buscarConta(titular, conta, LockModeType.NONE);
        var titularDaAnalise = contaBancaria.getTitulares().stream().filter(t -> t.cliente().equals(titular)).findFirst().orElseThrow();
        var cliente = clientes.buscarPorCpf(new Cpf(titularDaAnalise.titular().documento()));
        var qualificacao = cliente.getQualificacao();
        LocalDate hoje = agora.toLocalDate();
        Instant inicio = hoje.minusDays(DIAS - 1).atStartOfDay(agora.getZone()).toInstant();
        var movimentos = entidades.createQuery("""
                select new br.com.cesbank.cesbank.infraestrutura.cartoes.cartaocredito.PerfilCartaoConsulta$Movimento(
                    l.natureza, l.valor, l.instante)
                from LancamentoContaJpa l where l.conta.identificador = :conta and l.moeda = 'BRL'
                    and l.instante >= :inicio and l.instante <= :fim
                """, Movimento.class).setParameter("conta", Long.valueOf(conta)).setParameter("inicio", inicio)
                .setParameter("fim", agora.toInstant()).getResultList();
        return apurarPerfil(cliente.getDataCadastro(), cliente.getNascimento(), qualificacao.ocupacao(),
                qualificacao.renda().mensalizada(), contaBancaria.getSaldo().valor(), movimentos, agora);
    }

    static Perfil apurarPerfil(LocalDate cadastro, LocalDate nascimento, String ocupacao, BigDecimal rendaMensal,
            BigDecimal saldoAtual, List<Movimento> movimentos, ZonedDateTime agora) {
        var variacaoPorDia = new HashMap<LocalDate, BigDecimal>();
        var creditos = BigDecimal.ZERO;
        var debitos = BigDecimal.ZERO;
        for (var movimento : movimentos) {
            var data = movimento.instante().atZone(agora.getZone()).toLocalDate();
            if (movimento.natureza() == NaturezaLancamento.CREDITO) {
                creditos = creditos.add(movimento.valor());
                variacaoPorDia.merge(data, movimento.valor(), BigDecimal::add);
            } else {
                debitos = debitos.add(movimento.valor());
                variacaoPorDia.merge(data, movimento.valor().negate(), BigDecimal::add);
            }
        }
        var saldo = saldoAtual;
        var somaSaldos = BigDecimal.ZERO;
        for (int dias = 0; dias < DIAS; dias++) {
            var data = agora.toLocalDate().minusDays(dias);
            somaSaldos = somaSaldos.add(saldo);
            saldo = saldo.subtract(variacaoPorDia.getOrDefault(data, BigDecimal.ZERO));
        }
        return new Perfil(cadastro, nascimento, ocupacao, rendaMensal, creditos, debitos,
                somaSaldos.divide(BigDecimal.valueOf(DIAS), 2, RoundingMode.HALF_EVEN));
    }

    private ContaBancaria buscarConta(String titular, String conta, LockModeType bloqueio) {
        Validate.matchesPattern(conta, "[0-9]{1,18}", "Identificador de conta inválido.");
        var registro = entidades.find(ContaBancariaJpa.class, Long.valueOf(conta), bloqueio);
        if (registro == null) {
            throw new NoSuchElementException("Conta bancária não encontrada.");
        }
        var dominio = registro.paraDominio();
        if (!dominio.pertenceAo(titular) || !dominio.isAtiva() || !dominio.getSaldo().moeda().equals("BRL")) {
            throw new NoSuchElementException("Conta ativa em reais não encontrada para o titular.");
        }
        return dominio;
    }

}
