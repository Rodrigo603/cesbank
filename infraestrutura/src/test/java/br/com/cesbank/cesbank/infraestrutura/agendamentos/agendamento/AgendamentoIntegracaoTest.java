package br.com.cesbank.cesbank.infraestrutura.agendamentos.agendamento;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.*;
import br.com.cesbank.cesbank.dominio.operacoesbancarias.contabancaria.spi.*;
import java.time.LocalDate;
import java.util.NoSuchElementException;
import org.junit.jupiter.api.Test;

class AgendamentoIntegracaoTest {
  @Test
  void identidadeDelegaAoContratoExistente() {
    var identidade = mock(IClienteOperacoesConsulta.class);
    when(identidade.clienteAutenticado()).thenReturn("cliente-real");
    assertEquals(
        "cliente-real",
        new AgendamentoIntegracaoConfiguracao()
            .clienteAgendamento(identidade)
            .clienteAutenticado());
    verify(identidade).clienteAutenticado();
  }

  @Test
  void contaExigeTitularidadeEAtividadeSemConsultarSaldo() {
    var contas = mock(IContaBancariaRepositorio.class);
    var conta = mock(ContaBancaria.class);
    when(contas.buscarPorIdentificador(new ContaBancariaIdentificador("1"))).thenReturn(conta);
    when(conta.pertenceAo("u")).thenReturn(true);
    when(conta.isAtiva()).thenReturn(true);
    var adaptador = new AgendamentoIntegracaoConfiguracao().contaAgendamento(contas);
    adaptador.validarContaPropriaAtiva("u", "1");
    assertThrows(
        NoSuchElementException.class, () -> adaptador.validarContaPropriaAtiva("outro", "1"));
    when(conta.isAtiva()).thenReturn(false);
    assertThrows(IllegalStateException.class, () -> adaptador.validarContaPropriaAtiva("u", "1"));
    verify(conta, never()).getSaldo();
    verify(conta, never()).getSaldoDisponivel();
  }

  @Test
  void calendarioReutilizaFeriadosEFinsDeSemanaDaF003() {
    var calendario = new AgendamentoIntegracaoConfiguracao().calendarioAgendamento();
    assertFalse(calendario.diaUtil(LocalDate.of(2026, 12, 5)));
    assertFalse(calendario.diaUtil(LocalDate.of(2026, 11, 20)));
    assertFalse(calendario.diaUtil(LocalDate.of(2027, 2, 8)));
    assertTrue(calendario.diaUtil(LocalDate.of(2026, 12, 7)));
  }
}
