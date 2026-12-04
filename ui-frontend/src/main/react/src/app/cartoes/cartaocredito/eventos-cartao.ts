import { clienteConsultas } from '../../../d5/cliente-consultas';
import { chaveCartoes, consultaCartao, type Acao, type Cartao } from './cartao-api';

export type EventoCartao =
  | { tipo: 'emitido'; cartao: Cartao }
  | { tipo: 'alterado'; cartao: Cartao; identificador: string; acao: Acao };

type ObservadorCartao<E extends EventoCartao> = (evento: E) => void | Promise<void>;

export async function publicarEventoCartao<E extends EventoCartao>(
  evento: E,
  ...observadores: readonly ObservadorCartao<E>[]
): Promise<void> {
  for (const observar of observadores) {
    await observar(evento);
  }
}

export async function atualizarConsultasCartao(evento: EventoCartao): Promise<void> {
  if (evento.tipo === 'emitido') {
    await clienteConsultas.invalidateQueries({ queryKey: chaveCartoes });
    return;
  }

  clienteConsultas.setQueryData(consultaCartao(evento.identificador).queryKey, evento.cartao);
  await clienteConsultas.invalidateQueries({ queryKey: [...chaveCartoes, 'pesquisa'] });
}
