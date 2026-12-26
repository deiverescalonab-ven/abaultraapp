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


