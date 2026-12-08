import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaAlteracao,
  consultaDetalhe,
  agendamentoApi,
  atualizarAgendamentos,
  baseAgendamento,
} from './agendamento.api';
import { FormularioPagamento } from './FormularioPagamento';
import estilos from './agendamento.module.css';

export const loader = async ({ params }: { params: Record<string, string | undefined> }) => {
  await Promise.all([
    clienteConsultas.ensureQueryData(consultaDetalhe(params['identificador']!)),
    clienteConsultas.ensureQueryData(
      consultaAlteracao(params['identificador']!, params['ocorrencia']!),
    ),
  ]);
  return null;
};

export function EditarOcorrencia() {
  const { identificador, ocorrencia } = useParams();
  const { data: serie } = useSuspenseQuery(consultaDetalhe(identificador!));
  const { data } = useSuspenseQuery(consultaAlteracao(identificador!, ocorrencia!));
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const voltar = baseAgendamento + '/' + identificador + '/visualizacao';
  const acao = useMutation({
    mutationFn: (pagamento: Parameters<typeof agendamentoApi.alterar>[2]) =>
      agendamentoApi.alterar(identificador!, ocorrencia!, pagamento),
    onSuccess: async () => {
      await atualizarAgendamentos();
      publicar('sucesso', 'Ocorrência alterada');
      await navegar(voltar);
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const editavel = data.situacao !== 'EXECUTADA';
  return (
    <main className={estilos['tela']}>
      <h1>Editar ocorrência {data.numero}</h1>
      <Link to={voltar}>Voltar ao agendamento</Link>
      {serie.encerrado && data.situacao === 'PENDENTE' && (
        <p>
          A série está encerrada. Adiar esta ocorrência para uma data futura a deixará cancelada.
        </p>
      )}
      {(data.situacao === 'FALHADA' || data.situacao === 'CANCELADA') && (
        <p>
          A alteração dos dados preserva a situação {data.situacao.toLowerCase()}; para executar
          novamente, crie outro agendamento.
        </p>
      )}
      {editavel ? (
        <FormularioPagamento
          existente={data}
          referencias={{
            hoje: serie.hoje,
            frequencias: [],
            tipos: ['PIX', 'TRANSFERENCIA', 'BOLETO'],
          }}
          ocupado={acao.isPending}
          enviar={(d) => acao.mutate(d)}
        />
      ) : (
        <p>Esta ocorrência não pode mais ser alterada.</p>
      )}
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
    </main>
  );
}
