import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useNavigate, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  consultaAlteracao,
  favoritoApi,
  atualizarFavoritos,
  baseFavorito,
  tiposChave,
} from './favorito.api';
import type { Pedido } from './favorito.api';
import { FormularioFavorito } from './FormularioFavorito';
import estilos from './favorito.module.css';

export const loader = ({ params }: { params: Record<string, string | undefined> }) =>
  clienteConsultas.ensureQueryData(consultaAlteracao(params['identificador']!));
export function EditarFavorito() {
  const id = useParams()['identificador']!;
  const { data } = useSuspenseQuery(consultaAlteracao(id));
  const { publicar } = useNotificacoes();
  const navegar = useNavigate();
  const acao = useMutation({
    mutationFn: (p: Pedido) => favoritoApi.editar(id, p),
    onSuccess: async () => {
      await atualizarFavoritos();
      publicar('sucesso', 'Favorito alterado');
      await navegar(baseFavorito + '/pesquisa');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Editar favorito</h1>
      <Link to={baseFavorito + '/pesquisa'}>Meus favoritos</Link>
      {data.agregado.invalido && (
        <p role="status">Destino inválido: teste/revalide antes de usar novamente.</p>
      )}
      <FormularioFavorito
        existente={{ apelido: data.agregado.apelido, destino: data.agregado.destino.destino }}
        referencias={{ tipos: ['PIX', 'CONTA'], tiposChave }}
        ocupado={acao.isPending}
        enviar={(p) => acao.mutate(p)}
      />
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
    </main>
  );
}
