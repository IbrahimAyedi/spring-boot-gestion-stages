const { chromium } = require("playwright-core"),
  assert = require("assert");
// Réservé à une nouvelle instance de test StageFlow avec le bootstrap de démonstration.
const base = "http://127.0.0.1:18473",
  admin = process.env.QA_ADMIN;
assert(admin, "Renseigner QA_ADMIN depuis le secret du bac à sable");
const student = "ahmed.trabelsi@example.com",
  prof = "sami.benali@example.com",
  company = "Digital Solutions",
  sujet = "Développement d'une application de gestion des commandes";
const [a, b] = [crypto.randomUUID(), crypto.randomUUID()];
(async () => {
  const browser = await chromium.launch({ channel: "chrome", headless: true });
  const p = await browser.newPage({ viewport: { width: 1480, height: 980 } });
  p.setDefaultTimeout(12000);
  p.on("pageerror", (e) => console.log("JS", e.name));
  const loc = (s) => p.locator(s).first(),
    click = (s) => loc(s).click();
  const go = async (path) => {
    const res = await p.goto(base + path);
    assert(res.ok(), path + " " + res.status());
  };
  const check = async (txt) =>
    p.getByText(txt, { exact: false }).first().waitFor({ state: "visible" });
  async function fill(obj, root = "") {
    for (let [k, v] of Object.entries(obj))
      await loc(root + ' [name="' + k + '"]').fill(v);
  }
  async function login(username, password) {
    await go("/login");
    await fill({ username, password });
    await click('form[action="/login"] button[type=submit]');
    await p.waitForURL("**/dashboard");
    console.log("Connexion réussie");
  }
  async function logout() {
    await click('form[action="/logout"] button:visible');
    await p.waitForURL("**/login?logout");
  }
  async function api(path) {
    let res = await p.request.get(base + "/api/" + path);
    assert(res.ok(), path + " " + res.status());
    return res.json();
  }
  async function add(path, data) {
    await go(path + "/nouveau");
    await fill(data);
    await click("form.sf-management-form button[type=submit]");
    await p.waitForURL(base + path);
  }
  const pass = (v) => ({ motDePasse: v, confirmationMotDePasse: v });
  try {
    await login("demo-admin", admin);
    assert.equal((await api("statistiques")).etudiants, 3);
    for (const css of ["stageflow-app", "stageflow-tokens"])
      assert((await p.request.get(base + "/css/" + css + ".css")).ok());
    await go("/etudiants/nouveau");
    await fill({
      nom: "Trabelsi",
      prenom: "Ahmed",
      matricule: "000010",
      email: student,
      filiere: "GLID",
      motDePasse: a,
      confirmationMotDePasse: b,
    });
    await click("[data-secret]");
    assert.equal(await loc("#motDePasse").getAttribute("type"), "text");
    await click("form.sf-management-form button[type=submit]");
    await check("Les mots de passe ne correspondent pas");
    assert.equal(await loc("#nom").inputValue(), "Trabelsi");
    assert(!(await p.content()).includes(a));
    let e = (await api("etudiants")).find((x) => x.email === student);
    if (!e) {
      await add("/etudiants", {
        nom: "Trabelsi",
        prenom: "Ahmed",
        matricule: "000010",
        email: student,
        filiere: "GLID",
        ...pass(a),
      });
      await check("Étudiant et compte utilisateur créés");
      e = (await api("etudiants")).find((x) => x.email === student);
    }
    assert(e.compteActif);
    await go("/etudiants/" + e.id + "/compte");
    await check("Réinitialiser le mot de passe");
    await go("/admin/");
    async function nav(name) {
      await p.getByRole("button", { name, exact: true }).first().click();
    }
    await nav("Étudiants");
    await check(student);
    console.log("SSR -> React OK");
    await nav("Enseignants");
    let t = (await api("enseignants")).find((x) => x.email === prof);
    if (!t) {
      await p
        .getByText("Ajouter un enseignant", { exact: true })
        .first()
        .click();
      await fill(
        {
          nom: "Ben Ali",
          prenom: "Sami",
          email: prof,
          specialite: "Génie logiciel",
          ...pass(b),
        },
        "dialog[open]",
      );
      await click("dialog[open] button[type=submit]");
      await check("Enseignant et compte utilisateur créés");
      t = (await api("enseignants")).find((x) => x.email === prof);
    }
    assert(t.compteActif);
    await go("/enseignants");
    await check(prof);
    console.log("React -> SSR OK");
    let c = (await api("entreprises")).find((x) => x.nom === company);
    if (!c) {
      await add("/entreprises", {
        nom: company,
        adresse: "Sfax, Tunisie",
        email: "contact@digital-solutions.example",
      });
      c = (await api("entreprises")).find((x) => x.nom === company);
    }
    let stage = (await api("stages")).find((x) => x.sujet === sujet);
    if (!stage) {
      await go("/stages/nouveau");
      await fill({ sujet, dateDebut: "2026-12-01", dateFin: "2027-04-30" });
      for (const [name, row] of Object.entries({
        etudiantId: e,
        enseignantId: t,
        entrepriseId: c,
      }))
        await loc("#" + name).selectOption(String(row.id));
      await click("form.sf-management-form button[type=submit]");
      await p.waitForURL(base + "/stages");
      stage = (await api("stages")).find((x) => x.sujet === sujet);
    }
    const path = "/stages/" + stage.id;
    if (!(await api("stages/" + stage.id + "/etapes")).length)
      await add(path + "/etapes", {
        titre: "Conception commandes",
        ordre: "1",
      });
    console.log("affectation et étape OK");
    await logout();
    await login(student, a);
    assert.equal((await api("etudiant/stages")).length, 1);
    await go("/mon-stage");
    await check(sujet);
    const detail = "/mon-stage/" + stage.id;
    await go(detail);
    await check("Conception commandes");
    if (await loc("[name=commentaire]").count()) {
      await fill({ commentaire: "Modèle des commandes prêt" });
      await click('form[action$="/declarer"] button');
      await check("Modèle des commandes prêt");
    }
    if (!(await p.getByText("Schéma commandes").count())) {
      await go(detail + "/livrables/nouveau");
      await fill({
        titre: "Schéma commandes",
        description: "Premier schéma",
        lien: "https://example.com/commandes",
      });
      await click("form.sf-management-form button[type=submit]");
      await check("Schéma commandes");
    }
    console.log("avancement et livrable OK");
    await logout();
    await login(prof, b);
    assert.equal((await api("enseignant/stages")).length, 1);
    await go("/mes-stages");
    await check(sujet);
    await go(path + "/etapes");
    await check("Modèle des commandes prêt");
    if (!(await api("stages/" + stage.id + "/reunions")).length)
      await add(path + "/reunions", {
        sujet: "Point de conception",
        dateReunion: "2026-12-28T12:00",
        compteRendu: "Accord",
      });
    if (!(await api("stages/" + stage.id + "/observations")).length)
      await add(path + "/observations", {
        contenu: "Schéma cohérent",
        recommandation: "Ajouter les tests",
        dateObservation: "2026-12-28T12:30",
      });
    await go(path + "/etapes");
    if (await loc('form[action$="/valider"]').count())
      await click('form[action$="/valider"] button');
    console.log("enseignant OK");
    await logout();
    await login(student, a);
    await go(detail);
    await check("Schéma cohérent");
    await check("Ajouter les tests");
    await check("100");
    await logout();
    await login("demo-admin", admin);
    const stats = await api("statistiques");
    console.log(stats);
    for (const [k, v] of Object.entries({
      etudiants: 4,
      enseignants: 3,
      entreprises: 3,
      stages: 3,
      reunions: 3,
      observations: 3,
      etapes: 5,
      livrables: 3,
    }))
      assert.equal(stats[k], v);
    await go("/admin/");
    await nav("Étudiants");
    await p
      .locator("tr")
      .filter({ hasText: student })
      .getByText("Gérer le compte")
      .click();
    const nouveau = crypto.randomUUID();
    await fill(pass(nouveau), "dialog[open]");
    await click("dialog[open] button[type=submit]");
    await check("Compte utilisateur mis à jour");
    await go("/dashboard");
    await logout();
    await go("/login");
    await fill({ username: student, password: a });
    await click('form[action="/login"] button[type=submit]');
    await p.waitForURL("**/login?error");
    await login(student, nouveau);
    await go(detail);
    await check("Schéma cohérent");
    console.log(
      "Réinitialisation CSR, refus ancien secret, reconnexion et suivi OK",
    );
    console.log("PARCOURS OK");
  } catch (err) {
    console.log(
      "Échec",
      p.url(),
      err.name,
      err.stack
        .split("\n")
        .filter((l) => l.includes(".cjs:"))
        .slice(-2),
    );
    process.exitCode = 1;
  } finally {
    await browser.close();
  }
})();
