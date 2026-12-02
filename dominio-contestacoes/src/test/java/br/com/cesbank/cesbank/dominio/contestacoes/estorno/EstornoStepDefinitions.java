package br.com.cesbank.cesbank.dominio.contestacoes.estorno;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.MotivoDevolucao;
import br.com.cesbank.cesbank.dominio.contestacoes.contestacao.spi.INotificadorCliente;
import br.com.cesbank.cesbank.dominio.contestacoes.estorno.spi.IFalhasOperacao;
import br.com.cesbank.cesbank.dominio.spi.IRelogio;

import io.cucumber.java.pt.Dado;
import io.cucumber.java.pt.Então;
import io.cucumber.java.pt.Quando;

public final class EstornoStepDefinitions {
	private static final DateTimeFormatter DATA_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final List<FalhaOperacao> pendentes = new ArrayList<>();
	private final List<String> estornadas = new ArrayList<>();
	private final List<String> avisos = new ArrayList<>();
	private final IRelogio relogio = mock(IRelogio.class);
	private final IFalhasOperacao falhas = new IFalhasOperacao() {
		@Override
		public List<FalhaOperacao> listarDebitosSemCredito() {
			return List.copyOf(pendentes);
		}

		@Override
		public void estornar(FalhaOperacao falha, MotivoDevolucao motivo) {
			estornadas.add(falha.transacao() + ":" + motivo);
			pendentes.remove(falha);
		}
	};
	private final INotificadorCliente notificador = (cliente, mensagem, momento) -> avisos.add(cliente + ": " + mensagem);
	private final EstornoAutomaticoServico servico = new EstornoAutomaticoServico(falhas, notificador, relogio);
	private List<EstornoAutomatico> estornos = List.of();

	@Dado("que a operação {string} debitou {string} da conta {string} do cliente {string} e falhou em {string}")
	public void que_a_operacao_falhou(String transacao, String valor, String conta, String cliente, String momento) {
		pendentes.add(new FalhaOperacao(transacao, conta, cliente, new BigDecimal(valor),
				LocalDateTime.parse(momento, DATA_HORA)));
	}

	@Dado("que o momento atual do estorno é {string}")
	public void que_o_momento_atual_e(String momento) {
		when(relogio.agora()).thenReturn(LocalDateTime.parse(momento, DATA_HORA));
	}

	@Quando("a rotina de estorno automático roda")
	public void a_rotina_roda() {
		estornos = servico.estornarFalhas();
	}

	@Então("a operação {string} é estornada com o motivo {string}, dentro do prazo que termina em {string}")
	public void e_estornada_dentro_do_prazo(String transacao, String motivo, String prazo) {
		assertEquals(List.of(transacao + ":" + motivo), estornadas);
		var estorno = estornos.getFirst();
		assertEquals(LocalDateTime.parse(prazo, DATA_HORA), estorno.prazos().efetivarAte());
		assertTrue(estorno.isDentroDoPrazo());
	}

	@Então("a operação {string} é estornada fora do prazo")
	public void e_estornada_fora_do_prazo(String transacao) {
		assertEquals(List.of(transacao + ":BE08"), estornadas);
		assertFalse(estornos.getFirst().isDentroDoPrazo());
	}

	@Então("o cliente {string} é avisado com {string}")
	public void o_cliente_e_avisado(String cliente, String mensagem) {
		assertEquals(List.of(cliente + ": " + mensagem), avisos);
	}

	@Então("nenhum estorno é feito")
	public void nenhum_estorno() {
		assertTrue(estornos.isEmpty());
		assertTrue(estornadas.isEmpty());
	}
}
