import { useRef } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaInclusao,
  agendamentoApi,
  atualizarAgendamentos,
  baseAgendamento,
} from './agendamento.api';
import type { Pedido } from './agendamento.api';
import { FormularioPagamento } from './FormularioPagamento';
import estilos from './agendamento.module.css';
export const loader = () => clienteConsultas.ensureQueryData(consultaInclusao);
export function NovoAgendamento() {
  const { data } = useSuspenseQuery(consultaInclusao);
  const requisicao = useRef(crypto.randomUUID());
  const navegar = useNavigate();
  const { publicar } = useNotificacoes();
  const acao = useMutation({
    mutationFn: agendamentoApi.incluir,
    onSuccess: async (r) => {
      await atualizarAgendamentos();
      publicar('sucesso', 'Agendamento criado');
      await navegar(baseAgendamento + '/' + r.identificador + '/visualizacao');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Novo agendamento</h1>
      <p>Programe pagamentos avulsos ou recorrentes.</p>
      <Link to={baseAgendamento + '/pesquisa'}>Meus agendamentos</Link>
      <FormularioPagamento
        referencias={data}
        ocupado={acao.isPending}
        enviar={(d) => acao.mutate({ ...d, requisicao: requisicao.current } as Pedido)}
      />
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
    </main>
  );
}
