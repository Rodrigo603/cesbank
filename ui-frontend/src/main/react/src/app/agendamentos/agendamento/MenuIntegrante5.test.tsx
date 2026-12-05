import { render, screen } from '@testing-library/react';
import { QueryClientProvider } from '@tanstack/react-query';
import { MemoryRouter } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { consultaAutenticacao } from '../../../d5/autenticacao';
import { MenuIntegrante5 } from './MenuIntegrante5';

const permite = { incluir: false, buscar: true, alterar: false, excluir: false };
const nega = { ...permite, buscar: false };
function mostrar() {
  render(
    <QueryClientProvider client={clienteConsultas}>
      <MemoryRouter>
        <ul>
          <MenuIntegrante5 />
        </ul>
      </MemoryRouter>
    </QueryClientProvider>,
  );
}
afterEach(() => {
  clienteConsultas.clear();
  vi.unstubAllGlobals();
});

it('consulta apenas permissões próprias ausentes e não exibe ação sem autorização', async () => {
  clienteConsultas.setQueryData(consultaAutenticacao.queryKey, () => ({ usuario: 'u' }));
  const buscar = vi.fn(
    async (url: string) =>
      new Response(JSON.stringify(String(url).includes('/favoritos/') ? nega : permite), {
        headers: { 'Content-Type': 'application/json' },
      }),
  );
  vi.stubGlobal('fetch', buscar);
  mostrar();
  await screen.findByRole('link', { name: 'Agendamentos' });
  await screen.findByRole('link', { name: 'Extrato e comprovantes' });
  expect(screen.queryByRole('link', { name: 'Favoritos' })).not.toBeInTheDocument();
  expect(buscar).toHaveBeenCalledTimes(3);
  expect(buscar.mock.calls.every(([url]) => String(url).endsWith('/autorizacoes'))).toBe(true);
});

it('prioriza autorizacoesDe sem sobrescrever a autenticação nem consultar o fallback', () => {
  clienteConsultas.setQueryData(consultaAutenticacao.queryKey, () => ({
    usuario: 'u',
    agendamento: nega,
    favorito: permite,
    solicitacaoEmissao: nega,
  }));
  clienteConsultas.setQueryData(['Integrante5', 'autorizacoes', 'agendamento', 'u'], permite);
  const buscar = vi.fn();
  vi.stubGlobal('fetch', buscar);
  mostrar();
  expect(screen.getByRole('link', { name: 'Favoritos' })).toBeInTheDocument();
  expect(screen.queryByRole('link', { name: 'Agendamentos' })).not.toBeInTheDocument();
  expect(screen.queryByRole('link', { name: 'Extrato e comprovantes' })).not.toBeInTheDocument();
  expect(buscar).not.toHaveBeenCalled();
});
