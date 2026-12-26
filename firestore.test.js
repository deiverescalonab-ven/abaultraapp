const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const TECH_UID = "tech_123";
const SUP_UID = "sup_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function nowPast() {
  return new Date(Date.now() - 1000);
}

test("Technicians cannot list users or change their own role, but can edit avatar/displayName", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Carlos Técnico",
      email: "carlos@example.com",
      phone: "04141112233",
      avatarKey: "bolt",
      role: "TECNICO",
      assignedArea: "AREA_1",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Can update profile & avatar
  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).update({
      displayName: "Carlos Pérez",
      avatarKey: "router",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Cannot escalate own role
  await assertFails(
    techDb.collection("users").doc(TECH_UID).update({
      role: "SUPERVISOR",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Cannot list all users
  await assertFails(techDb.collection("users").get());
});

test("Supervisors can list users and update roles between TECNICO and SUPERVISOR", async () => {
  const ts = nowPast();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(SUP_UID).set({
      uid: SUP_UID,
      displayName: "Laura Supervisor",
      email: "laura@example.com",
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await ctx.firestore().collection("users").doc(TECH_UID).set({
      uid: TECH_UID,
      displayName: "Carlos Técnico",
      email: "carlos@example.com",
      role: "TECNICO",
      assignedArea: "AREA_1",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const supDb = testEnv.authenticatedContext(SUP_UID).firestore();
  await assertSucceeds(supDb.collection("users").get());
  await assertSucceeds(
    supDb.collection("users").doc(TECH_UID).update({
      role: "SUPERVISOR",
      assignedArea: "AREA_2",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  // Supervisor cannot promote someone to ADMIN
  await assertFails(
    supDb.collection("users").doc(TECH_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("ONUs and SupportTickets (Instalacion & Reparacion) validate cleanly", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("onus").doc("onu_1").set({
      userId: TECH_UID,
      serialNumber: "HWTC12345678",
      model: "Huawei HG8145V5",
      fatId: "fat_1",
      fatCode: "FAT-101-A",
      centralId: "cen_1",
      clientName: "Maria Gomez",
      area: "AREA_1",
      opticalPowerDbm: -19.2,
      latitude: 10.491,
      longitude: -66.854,
      status: "ACTIVA",
      notes: "Señal óptima",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_1").set({
      userId: TECH_UID,
      ticketCode: "INST-001",
      type: "INSTALACION",
      title: "Instalación residencial 600 Mbps",
      clientName: "Maria Gomez",
      contractNumber: "ABA-0012",
      fatCode: "FAT-101-A",
      onuSerial: "HWTC12345678",
      area: "AREA_1",
      priority: "ALTA",
      status: "EN_PROCESO",
      technicianName: "Carlos",
      address: "Av. Principal Edif. Sol",
      latitude: 10.491,
      longitude: -66.854,
      notes: "Cable drop 45m",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_2").set({
      userId: TECH_UID,
      ticketCode: "REP-004",
      type: "REPARACION",
      title: "Atenuación alta en conector SC/APC",
      clientName: "Pedro Ruiz",
      contractNumber: "ABA-0098",
      fatCode: "FAT-204-B",
      onuSerial: "ZTEG98765432",
      area: "AREA_2",
      priority: "ALTA",
      status: "PENDIENTE",
      technicianName: "Carlos",
      address: "Calle 8 Qta. Verde",
      latitude: 10.488,
      longitude: -66.861,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invalid ticket type must fail
  await assertFails(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_bad").set({
      userId: TECH_UID,
      ticketCode: "BAD-1",
      type: "OTRO",
      title: "Invalido",
      clientName: "Test",
      contractNumber: "1",
      fatCode: "F1",
      onuSerial: "S1",
      area: "AREA_1",
      priority: "BAJA",
      status: "PENDIENTE",
      technicianName: "Carlos",
      address: "X",
      latitude: 10.0,
      longitude: -66.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Bootstrapped verified admin can create ADMIN profile", async () => {
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "deiver.escalonab@gmail.com",
    email_verified: true,
  }).firestore();
  const ts = nowPast();
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      displayName: "Deiver Escalona",
      email: "deiver.escalonab@gmail.com",
      role: "ADMIN",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("ODNs and FAT ports initialize as LIBRE and validate transitions cleanly", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("odns").doc("odn_1").set({
      userId: TECH_UID,
      centralId: "cen_1",
      centralCode: "CEN-01",
      code: "ODN-01",
      name: "ODN Sector Norte",
      area: "AREA_1",
      splitterRatio: "1:16",
      capacityFats: 16,
      status: "ACTIVA",
      latitude: 10.491,
      longitude: -66.854,
      notes: "Troncal principal",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("fats").doc("fat_odn_1").set({
      userId: TECH_UID,
      nodeId: "",
      nodeCode: "CEN-01",
      centralId: "cen_1",
      odnId: "odn_1",
      odnCode: "ODN-01",
      code: "FAT-01-A",
      name: "Poste 14 Av. Norte",
      area: "AREA_1",
      latitude: 10.492,
      longitude: -66.855,
      totalPorts: 8,
      usedPorts: 0,
      opticalPowerDbm: -18.5,
      status: "ACTIVA",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const portRef = techDb
    .collection("users").doc(TECH_UID)
    .collection("fats").doc("fat_odn_1")
    .collection("ports").doc("p_1");

  await assertSucceeds(
    portRef.set({
      userId: TECH_UID,
      fatId: "fat_odn_1",
      portNumber: 1,
      status: "LIBRE",
      clientName: "",
      onuSerial: "",
      notes: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    portRef.update({
      status: "OCUPADO",
      clientName: "Ana Torres",
      onuSerial: "HWTC00112233",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertFails(
    portRef.update({
      status: "INVALIDO",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Full Installation ticket fields validate cleanly and reject invalid installationType or dropMeters", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_full").set({
      userId: TECH_UID,
      ticketCode: "INS-501",
      type: "INSTALACION",
      title: "Instalación Nueva · Maria Gomez",
      clientName: "Maria Gomez",
      contractNumber: "V-20123456",
      centralId: "cen_1",
      centralCode: "CEN-01",
      odnId: "odn_1",
      odnCode: "ODN-01",
      fatId: "fat_1",
      fatCode: "FAT-01-A",
      portNumber: 3,
      installationType: "INSTALACION_NUEVA",
      clientIdNumber: "20123456",
      clientPhone: "04141234567",
      visitDate: "2026-12-26",
      fatPowerDbm: -17.8,
      rosetaPowerDbm: -19.4,
      dropMeters: 65.5,
      crew: "Cuadrilla Norte #2: Luis Pérez, José Gómez",
      sheetPhotoUri: "file:///data/user/0/app/files/planillas/p1.jpg",
      onuSerial: "",
      area: "AREA_1",
      priority: "MEDIA",
      status: "COMPLETADA",
      technicianName: "Carlos Técnico",
      address: "Av. Bolívar Casa 14",
      latitude: 10.491,
      longitude: -66.854,
      notes: "Planilla verificada",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject invalid installationType
  await assertFails(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_bad_kind").set({
      userId: TECH_UID,
      ticketCode: "INS-502",
      type: "INSTALACION",
      title: "Inválida",
      clientName: "Test User",
      contractNumber: "1",
      fatCode: "FAT-01-A",
      installationType: "INVALIDA",
      onuSerial: "",
      area: "AREA_1",
      priority: "MEDIA",
      status: "PENDIENTE",
      technicianName: "Carlos",
      address: "Dir",
      latitude: 10.0,
      longitude: -66.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject negative dropMeters
  await assertFails(
    techDb.collection("users").doc(TECH_UID).collection("support_tickets").doc("tk_bad_drop").set({
      userId: TECH_UID,
      ticketCode: "INS-503",
      type: "INSTALACION",
      title: "Inválida",
      clientName: "Test User",
      contractNumber: "1",
      fatCode: "FAT-01-A",
      dropMeters: -10.0,
      onuSerial: "",
      area: "AREA_1",
      priority: "MEDIA",
      status: "PENDIENTE",
      technicianName: "Carlos",
      address: "Dir",
      latitude: 10.0,
      longitude: -66.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Reparaciones collection validates full repair records, isolates owners, and rejects invalid inputs", async () => {
  const techDb = testEnv.authenticatedContext(TECH_UID).firestore();
  const otherDb = testEnv.authenticatedContext("other_999").firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = nowPast();

  const repairRef = techDb
    .collection("users").doc(TECH_UID)
    .collection("reparaciones").doc("REP-10482");

  await assertSucceeds(
    repairRef.set({
      userId: TECH_UID,
      reportId: "REP-10482",
      sourceInstallationId: "tk_full",
      clientName: "Maria Gomez",
      clientIdNumber: "20123456",
      clientPhone: "04141234567",
      centralId: "cen_1",
      centralCode: "CEN-01",
      odnId: "odn_1",
      odnCode: "ODN-01",
      fatId: "fat_1",
      fatCode: "FAT-01-A",
      portNumber: 5,
      installationType: "INSTALACION_NUEVA",
      visitDate: "2026-12-20",
      fatPowerDbm: -17.5,
      rosetaPowerDbm: -19.2,
      dropMeters: 78.0,
      crew: "Cuadrilla Reparación #1",
      sheetPhotoUri: "",
      area: "AREA_1",
      status: "COMPLETADA",
      technicianName: "Carlos Técnico",
      address: "Av. Bolívar Casa 14",
      latitude: 10.491,
      longitude: -66.854,
      repairDate: "2026-12-26",
      repairComments: "Se reemplazó cable drop dañado y se migró al puerto #5.",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Update editable fields (drop meters, optical power, comments)
  await assertSucceeds(
    repairRef.update({
      portNumber: 6,
      dropMeters: 82.5,
      fatPowerDbm: -17.2,
      rosetaPowerDbm: -18.9,
      repairComments: "Ajuste fino de conector SC/APC.",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Unauthenticated and cross-user reads/writes must fail
  await assertFails(
    unauthDb.collection("users").doc(TECH_UID).collection("reparaciones").doc("REP-10482").get()
  );
  await assertFails(
    otherDb.collection("users").doc(TECH_UID).collection("reparaciones").doc("REP-10482").get()
  );
  await assertFails(
    otherDb.collection("users").doc(TECH_UID).collection("reparaciones").doc("REP-X").set({
      userId: TECH_UID,
      reportId: "REP-X",
      clientName: "Intruso",
      area: "AREA_1",
      status: "PENDIENTE",
      technicianName: "X",
      latitude: 10.0,
      longitude: -66.0,
      repairDate: "2026-12-26",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Missing reportId must fail
  await assertFails(
    techDb.collection("users").doc(TECH_UID).collection("reparaciones").doc("REP-BAD-1").set({
      userId: TECH_UID,
      reportId: "",
      clientName: "Maria Gomez",
      area: "AREA_1",
      status: "PENDIENTE",
      technicianName: "Carlos",
      latitude: 10.0,
      longitude: -66.0,
      repairDate: "2026-12-26",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Negative dropMeters must fail
  await assertFails(
    techDb.collection("users").doc(TECH_UID).collection("reparaciones").doc("REP-BAD-2").set({
      userId: TECH_UID,
      reportId: "REP-BAD-2",
      clientName: "Maria Gomez",
      dropMeters: -5.0,
      area: "AREA_1",
      status: "PENDIENTE",
      technicianName: "Carlos",
      latitude: 10.0,
      longitude: -66.0,
      repairDate: "2026-12-26",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Bootstrapped verified supervisor escalonab7@gmail.com can create, upgrade own profile to SUPERVISOR, and list users (but not ADMIN)", async () => {
  const BOOT_SUP_UID = "boot_sup_001";
  const ts = nowPast();
  const bootSupDb = testEnv.authenticatedContext(BOOT_SUP_UID, {
    email: "escalonab7@gmail.com",
    email_verified: true,
  }).firestore();

  // Can create profile directly as SUPERVISOR
  await assertSucceeds(
    bootSupDb.collection("users").doc(BOOT_SUP_UID).set({
      uid: BOOT_SUP_UID,
      displayName: "Supervisor aba ultra",
      email: "escalonab7@gmail.com",
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Can list users
  await assertSucceeds(bootSupDb.collection("users").get());

  // Cannot escalate self to ADMIN
  await assertFails(
    bootSupDb.collection("users").doc(BOOT_SUP_UID).update({
      role: "ADMIN",
      assignedArea: "TODAS",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Existing TECNICO profile for escalonab7@gmail.com can self-upgrade to SUPERVISOR
  const EXISTING_UID = "boot_sup_existing";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(EXISTING_UID).set({
      uid: EXISTING_UID,
      displayName: "Cuenta Activa",
      email: "escalonab7@gmail.com",
      role: "TECNICO",
      assignedArea: "AREA_1",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const existingDb = testEnv.authenticatedContext(EXISTING_UID, {
    email: "escalonab7@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    existingDb.collection("users").doc(EXISTING_UID).update({
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      updatedAt: new Date(Date.now() - 50),
    })
  );

  // Unverified escalonab7@gmail.com cannot self-upgrade
  const UNVERIFIED_UID = "boot_sup_unverified";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(UNVERIFIED_UID).set({
      uid: UNVERIFIED_UID,
      displayName: "No Verificado",
      email: "escalonab7@gmail.com",
      role: "TECNICO",
      assignedArea: "AREA_1",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const unverifiedDb = testEnv.authenticatedContext(UNVERIFIED_UID, {
    email: "escalonab7@gmail.com",
    email_verified: false,
  }).firestore();

  await assertFails(
    unverifiedDb.collection("users").doc(UNVERIFIED_UID).update({
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      updatedAt: new Date(Date.now() - 50),
    })
  );
});

test("Suspended users lose operational & supervisor access, ADMIN is protected, and re-authorization restores access", async () => {
  const ts = nowPast();
  const SUSP_TECH_UID = "susp_tech_01";
  const SUSP_SUP_UID = "susp_sup_02";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ADMIN_UID).set({
      uid: ADMIN_UID,
      displayName: "Admin Principal",
      email: "deiver.escalonab@gmail.com",
      role: "ADMIN",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUP_UID).set({
      uid: SUP_UID,
      displayName: "Supervisor Activo",
      email: "sup@example.com",
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUSP_TECH_UID).set({
      uid: SUSP_TECH_UID,
      displayName: "Técnico Suspendido",
      email: "techsusp@example.com",
      role: "TECNICO",
      assignedArea: "AREA_1",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
    await db.collection("users").doc(SUSP_SUP_UID).set({
      uid: SUSP_SUP_UID,
      displayName: "Supervisor Suspendido",
      email: "supsusp@example.com",
      role: "SUPERVISOR",
      assignedArea: "TODAS",
      biometricEnabled: false,
      notificationsEnabled: true,
      active: false,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const supDb = testEnv.authenticatedContext(SUP_UID).firestore();
  const suspTechDb = testEnv.authenticatedContext(SUSP_TECH_UID).firestore();
  const suspSupDb = testEnv.authenticatedContext(SUSP_SUP_UID).firestore();

  // Supervisor cannot suspend or modify ADMIN
  await assertFails(
    supDb.collection("users").doc(ADMIN_UID).update({
      active: false,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    supDb.collection("users").doc(ADMIN_UID).update({
      role: "TECNICO",
      updatedAt: new Date(Date.now() - 90),
    })
  );

  // Supervisor suspends technician
  await assertSucceeds(
    supDb.collection("users").doc(SUSP_TECH_UID).update({
      active: false,
      updatedAt: new Date(Date.now() - 80),
    })
  );

  // Suspended technician can still read own profile (to display SuspendedAccessScreen)
  await assertSucceeds(suspTechDb.collection("users").doc(SUSP_TECH_UID).get());

  // Suspended technician is blocked from reading/writing operational data
  await assertFails(suspTechDb.collection("users").doc(SUSP_TECH_UID).collection("centrals").get());
  await assertFails(
    suspTechDb.collection("users").doc(SUSP_TECH_UID).collection("centrals").doc("c1").set({
      userId: SUSP_TECH_UID,
      code: "CEN-01",
      name: "Central Norte",
      area: "AREA_1",
      address: "Av 1",
      latitude: 10.49,
      longitude: -66.85,
      capacityPorts: 100,
      status: "ACTIVA",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Suspended supervisor cannot list users or modify anyone
  await assertFails(suspSupDb.collection("users").get());
  await assertFails(
    suspSupDb.collection("users").doc(SUSP_TECH_UID).update({
      active: true,
      updatedAt: new Date(Date.now() - 60),
    })
  );

  // Active supervisor re-authorizes technician -> access restored
  await assertSucceeds(
    supDb.collection("users").doc(SUSP_TECH_UID).update({
      active: true,
      updatedAt: new Date(Date.now() - 50),
    })
  );
  await assertSucceeds(suspTechDb.collection("users").doc(SUSP_TECH_UID).collection("centrals").get());
});


