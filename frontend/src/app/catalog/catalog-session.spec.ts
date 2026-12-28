import { CatalogSession } from './catalog-session';

describe('Preferências do catálogo', () => {
  let session: CatalogSession;

  beforeEach(() => {
    session = new CatalogSession();
    session.reset(7);
  });

  afterEach(() => session.reset());

  it('mantém favoritas e recentes sem repetir a matéria reaberta', () => {
    session.toggle(12);
    session.toggle(18);
    session.toggle(12);
    session.visit(18);
    session.visit(12);
    session.visit(18);

    const reloaded = new CatalogSession();
    reloaded.resume(7);
    expect(reloaded.favorites()).toEqual([18]);
    expect(reloaded.recent()).toEqual([18, 12]);
  });

  it('descarta as seleções ao encerrar o acesso ou mudar de titular', () => {
    session.toggle(18);
    session.visit(12);
    session.reset();
    session.resume(7);
    expect(session.favorites()).toEqual([]);
    expect(session.recent()).toEqual([]);

    session.toggle(18);
    session.visit(12);
    session.resume(8);
    expect(session.favorites()).toEqual([]);
    expect(session.recent()).toEqual([]);
  });
});
