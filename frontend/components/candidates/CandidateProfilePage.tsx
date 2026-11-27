"use client";

import { type ReactNode, useCallback, useEffect, useMemo, useState } from "react";
import { useParams, useRouter, useSearchParams } from "next/navigation";
import { AppShell } from "@/components/layout";
import RequireAuth from "@/components/auth/RequireAuth";
import { useAuth } from "@/components/auth/AuthProvider";
import CanWrite, { useCanWrite } from "@/components/auth/CanWrite";
import CandidateForm, {
  candidateToPayload,
} from "@/components/candidates/CandidateForm";
import UploadResumeModal from "@/components/resumes/UploadResumeModal";
import {
  Button,
  ConfirmDialog,
  EmptyState,
  ErrorState,
  InputField,
  Modal,
  SelectField,
  TableSkeleton,
  TextareaField,
  Toast,
  ToastMessage,
} from "@/components/ui";
import {
  AcademicGrade,
  AcademicGradePayload,
  Affiliation,
  AffiliationPayload,
  AuditActivity,
  AuditActivityPayload,
  Candidate,
  CandidateDocument,
  CandidateResume,
  CandidateResumePayload,
  CandidateResumesResponse,
  CandidateUpdatePayload,
  CatalogOption,
  CourseTaught,
  CourseTaughtPayload,
  CurrentJob,
  CurrentJobPayload,
  Distinction,
  DistinctionPayload,
  LanguageSkill,
  LanguageSkillPayload,
  Postulation,
  PostulationsResponse,
  ProfessionalExperience,
  ProfessionalExperiencePayload,
  Publication,
  PublicationPayload,
  RelativeDeclaration,
  RelativeDeclarationPayload,
  TeachingExperience,
  TeachingExperiencePayload,
  WorkReference,
  WorkReferencePayload,
} from "@/types";
import {
  formatApiDateForDisplay,
  formatApiMonthForDisplay,
  formatApiYearForDisplay,
  getPresentDateLimit,
} from "@/lib/dates";
import { formatPlaceCountry, parsePlaceCountry } from "@/lib/locations";

type Tab = "profile" | "resumes" | "documents" | "postulations" | "activity";
type CurriculumView = "formation" | "experience" | "recognition" | "relations";
type ProfileCompletionTarget = "personal" | "resumes" | "formation" | "experience" | "recognition" | "documents";
type CurriculumSection = "academic" | "language" | "currentJob" | "professional" | "teaching" | "course" | "publication" | "distinction" | "affiliation" | "reference" | "relative" | "audit";
type CurriculumDeleteTarget = {
  section: CurriculumSection;
  id: string;
  label: string;
};
type ResumeFormPayload = CandidateResumePayload & { file?: File };
type ProfileCompletionItem = {
  label: string;
  completed: number;
  total: number;
  target: ProfileCompletionTarget;
};
type ProfileCompletion = {
  percentage: number;
  items: ProfileCompletionItem[];
};

export default function CandidateProfilePage() {
  return (
    <RequireAuth>
      <CandidateProfileContent />
    </RequireAuth>
  );
}

function CandidateProfileContent() {
  const params = useParams<{ id: string }>();
  const searchParams = useSearchParams();
  const router = useRouter();
  const { user } = useAuth();
  const canWrite = useCanWrite();
  const [candidate, setCandidate] = useState<Candidate | null>(null);
  const [resumes, setResumes] = useState<CandidateResume[]>([]);
  const [academicGrades, setAcademicGrades] = useState<AcademicGrade[]>([]);
  const [languageSkills, setLanguageSkills] = useState<LanguageSkill[]>([]);
  const [currentJob, setCurrentJob] = useState<CurrentJob | null>(null);
  const [professionalExperiences, setProfessionalExperiences] = useState<ProfessionalExperience[]>([]);
  const [teachingExperiences, setTeachingExperiences] = useState<TeachingExperience[]>([]);
  const [coursesTaught, setCoursesTaught] = useState<CourseTaught[]>([]);
  const [publications, setPublications] = useState<Publication[]>([]);
  const [distinctions, setDistinctions] = useState<Distinction[]>([]);
  const [affiliations, setAffiliations] = useState<Affiliation[]>([]);
  const [workReferences, setWorkReferences] = useState<WorkReference[]>([]);
  const [relativeDeclarations, setRelativeDeclarations] = useState<RelativeDeclaration[]>([]);
  const [auditActivities, setAuditActivities] = useState<AuditActivity[]>([]);
  const [publicationTypes, setPublicationTypes] = useState<CatalogOption[]>([]);
  const [distinctionClasses, setDistinctionClasses] = useState<CatalogOption[]>([]);
  const [distinctionTypes, setDistinctionTypes] = useState<CatalogOption[]>([]);
  const [auditTypes, setAuditTypes] = useState<CatalogOption[]>([]);
  const [postulations, setPostulations] = useState<Postulation[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState("");
  const [tab, setTab] = useState<Tab>(() => searchParams.get("tab") === "resumes" ? "resumes" : "profile");
  const [curriculumView, setCurriculumView] = useState<CurriculumView>("formation");
  const [editing, setEditing] = useState(false);
  const [creatingResume, setCreatingResume] = useState(false);
  const [editingResume, setEditingResume] = useState<CandidateResume | null>(null);
  const [resumeDeleteTarget, setResumeDeleteTarget] = useState<CandidateResume | null>(null);
  const [creatingAcademicGrade, setCreatingAcademicGrade] = useState(false);
  const [creatingLanguageSkill, setCreatingLanguageSkill] = useState(false);
  const [editingAcademicGrade, setEditingAcademicGrade] = useState<AcademicGrade | null>(null);
  const [editingLanguageSkill, setEditingLanguageSkill] = useState<LanguageSkill | null>(null);
  const [editingCurrentJob, setEditingCurrentJob] = useState(false);
  const [creatingProfessionalExperience, setCreatingProfessionalExperience] = useState(false);
  const [creatingTeachingExperience, setCreatingTeachingExperience] = useState(false);
  const [editingProfessionalExperience, setEditingProfessionalExperience] = useState<ProfessionalExperience | null>(null);
  const [editingTeachingExperience, setEditingTeachingExperience] = useState<TeachingExperience | null>(null);
  const [creatingCourseTaught, setCreatingCourseTaught] = useState(false);
  const [editingCourseTaught, setEditingCourseTaught] = useState<CourseTaught | null>(null);
  const [creatingPublication, setCreatingPublication] = useState(false);
  const [editingPublication, setEditingPublication] = useState<Publication | null>(null);
  const [creatingDistinction, setCreatingDistinction] = useState(false);
  const [editingDistinction, setEditingDistinction] = useState<Distinction | null>(null);
  const [creatingAffiliation, setCreatingAffiliation] = useState(false);
  const [editingAffiliation, setEditingAffiliation] = useState<Affiliation | null>(null);
  const [creatingWorkReference, setCreatingWorkReference] = useState(false);
  const [editingWorkReference, setEditingWorkReference] = useState<WorkReference | null>(null);
  const [creatingRelativeDeclaration, setCreatingRelativeDeclaration] = useState(false);
  const [editingRelativeDeclaration, setEditingRelativeDeclaration] = useState<RelativeDeclaration | null>(null);
  const [creatingAuditActivity, setCreatingAuditActivity] = useState(false);
  const [editingAuditActivity, setEditingAuditActivity] = useState<AuditActivity | null>(null);
  const [deleteTarget, setDeleteTarget] = useState<CurriculumDeleteTarget | null>(null);
  const [uploading, setUploading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [toast, setToast] = useState<ToastMessage | null>(null);

  useEffect(() => {
    if (canWrite && searchParams.get("edit") === "true") setEditing(true);
  }, [canWrite, searchParams]);

  useEffect(() => {
    const created = searchParams.get("created") === "true";
    const resumeImported = searchParams.get("resumeImported") === "true";
    const postulationCreated = searchParams.get("postulationCreated") === "true";
    if (!created && !resumeImported && !postulationCreated) return;

    setToast({
      type: "success",
      text: created && resumeImported && postulationCreated
        ? "Candidato, hoja de vida y postulación creados correctamente."
        : resumeImported && postulationCreated
          ? "Hoja de vida y postulación creadas correctamente."
        : created && resumeImported
          ? "Candidato y hoja de vida importados correctamente."
        : created
          ? "Candidato creado correctamente."
          : postulationCreated
            ? "Postulación creada correctamente."
            : "Hoja de vida importada correctamente.",
    });
    const nextParams = new URLSearchParams(searchParams.toString());
    nextParams.delete("created");
    nextParams.delete("resumeImported");
    nextParams.delete("postulationCreated");
    const query = nextParams.toString();
    router.replace(
      `/home/candidates/${encodeURIComponent(params.id)}${query ? `?${query}` : ""}`,
      { scroll: false },
    );
  }, [params.id, router, searchParams]);

  const load = useCallback(async () => {
    setLoading(true);
    setError("");
    try {
      const [
        candidateResponse,
        resumesResponse,
        documentsResponse,
        postulationsResponse,
        publicationTypesResponse,
        auditTypesResponse,
        distinctionClassesResponse,
        distinctionTypesResponse,
      ] = await Promise.all([
        fetch(`/api/candidates/${params.id}`, { cache: "no-store" }),
        fetch(`/api/candidates/${params.id}/resumes`, { cache: "no-store" }),
        fetch(`/api/candidates/${params.id}/documents`, { cache: "no-store" }),
        fetch("/api/postulations", { cache: "no-store" }),
        fetch("/api/catalogs/publication-types", { cache: "no-store" }),
        fetch("/api/catalogs/audit-types", { cache: "no-store" }),
        fetch("/api/catalogs/distinction-classes", { cache: "no-store" }),
        fetch("/api/catalogs/distinction-types", { cache: "no-store" }),
      ]);
      const candidateData = (await candidateResponse.json()) as {
        candidate?: Candidate;
        message?: string;
      };
      if (!candidateResponse.ok || !candidateData.candidate) {
        throw new Error(candidateData.message ?? "No fue posible cargar el perfil.");
      }
      const resumesData = (await resumesResponse.json()) as CandidateResumesResponse & {
        message?: string;
      };
      if (!resumesResponse.ok) {
        throw new Error(resumesData.message ?? "No fue posible cargar las hojas de vida.");
      }
      const documentsData = (await documentsResponse.json()) as { documents?: CandidateDocument[]; message?: string };
      if (!documentsResponse.ok || !documentsData.documents) {
        throw new Error(documentsData.message ?? "No fue posible cargar los documentos de respaldo.");
      }
      const publicationTypesData = (await publicationTypesResponse.json()) as {
        options?: CatalogOption[];
        message?: string;
      };
      const distinctionClassesData = (await distinctionClassesResponse.json()) as {
        options?: CatalogOption[];
        message?: string;
      };
      const auditTypesData = (await auditTypesResponse.json()) as {
        options?: CatalogOption[];
        message?: string;
      };
      const distinctionTypesData = (await distinctionTypesResponse.json()) as {
        options?: CatalogOption[];
        message?: string;
      };
      if (!publicationTypesResponse.ok || !publicationTypesData.options) {
        throw new Error(publicationTypesData.message ?? "No fue posible cargar los tipos de publicación.");
      }
      if (!distinctionClassesResponse.ok || !distinctionClassesData.options) {
        throw new Error(distinctionClassesData.message ?? "No fue posible cargar las clases de distinción.");
      }
      if (!auditTypesResponse.ok || !auditTypesData.options) {
        throw new Error(auditTypesData.message ?? "No fue posible cargar los tipos de auditoría.");
      }
      if (!distinctionTypesResponse.ok || !distinctionTypesData.options) {
        throw new Error(distinctionTypesData.message ?? "No fue posible cargar los tipos de distinción.");
      }
      setPublicationTypes(publicationTypesData.options);
      setDistinctionClasses(distinctionClassesData.options);
      setDistinctionTypes(distinctionTypesData.options);
      setAuditTypes(auditTypesData.options);
      const orderedResumes = [...resumesData.resumes].sort(
        (a, b) => b.version - a.version,
      );
      const currentResume = orderedResumes[0];
      if (currentResume) {
        const [
          academicResponse,
          languagesResponse,
          currentJobResponse,
          professionalResponse,
          teachingResponse,
          coursesResponse,
          publicationsResponse,
          distinctionsResponse,
          affiliationsResponse,
          workReferencesResponse,
          relativeDeclarationsResponse,
          auditActivitiesResponse,
        ] = await Promise.all([
          fetch(`/api/resumes/${currentResume.id}/academic-grades`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/language-skills`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/current-job`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/professional-experiences`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/teaching-experiences`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/courses-taught`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/publications`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/distinctions`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/affiliations`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/work-references`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/relative-declarations`, { cache: "no-store" }),
          fetch(`/api/resumes/${currentResume.id}/audit-activities`, { cache: "no-store" }),
        ]);
        const academicData = (await academicResponse.json()) as {
          academicGrades?: AcademicGrade[];
          message?: string;
        };
        const languagesData = (await languagesResponse.json()) as {
          languageSkills?: LanguageSkill[];
          message?: string;
        };
        const currentJobData = (await currentJobResponse.json()) as {
          currentJob?: CurrentJob | null;
          message?: string;
        };
        const professionalData = (await professionalResponse.json()) as {
          professionalExperiences?: ProfessionalExperience[];
          message?: string;
        };
        const teachingData = (await teachingResponse.json()) as {
          teachingExperiences?: TeachingExperience[];
          message?: string;
        };
        const coursesData = (await coursesResponse.json()) as {
          coursesTaught?: CourseTaught[];
          message?: string;
        };
        const publicationsData = (await publicationsResponse.json()) as {
          publications?: Publication[];
          message?: string;
        };
        const distinctionsData = (await distinctionsResponse.json()) as {
          distinctions?: Distinction[];
          message?: string;
        };
        const affiliationsData = (await affiliationsResponse.json()) as {
          affiliations?: Affiliation[];
          message?: string;
        };
        const workReferencesData = (await workReferencesResponse.json()) as {
          workReferences?: WorkReference[];
          message?: string;
        };
        const relativeDeclarationsData = (await relativeDeclarationsResponse.json()) as {
          relativeDeclarations?: RelativeDeclaration[];
          message?: string;
        };
        const auditActivitiesData = (await auditActivitiesResponse.json()) as {
          auditActivities?: AuditActivity[];
          message?: string;
        };
        if (!academicResponse.ok || !academicData.academicGrades) {
          throw new Error(academicData.message ?? "No fue posible cargar la formación académica.");
        }
        if (!languagesResponse.ok || !languagesData.languageSkills) {
          throw new Error(languagesData.message ?? "No fue posible cargar los idiomas.");
        }
        if (!currentJobResponse.ok || currentJobData.currentJob === undefined) {
          throw new Error(currentJobData.message ?? "No fue posible cargar el trabajo actual.");
        }
        if (!professionalResponse.ok || !professionalData.professionalExperiences) {
          throw new Error(professionalData.message ?? "No fue posible cargar la experiencia profesional.");
        }
        if (!teachingResponse.ok || !teachingData.teachingExperiences) {
          throw new Error(teachingData.message ?? "No fue posible cargar la experiencia docente.");
        }
        if (!coursesResponse.ok || !coursesData.coursesTaught) {
          throw new Error(coursesData.message ?? "No fue posible cargar los cursos dictados.");
        }
        if (!publicationsResponse.ok || !publicationsData.publications) {
          throw new Error(publicationsData.message ?? "No fue posible cargar las publicaciones.");
        }
        if (!distinctionsResponse.ok || !distinctionsData.distinctions) {
          throw new Error(distinctionsData.message ?? "No fue posible cargar las distinciones.");
        }
        if (!affiliationsResponse.ok || !affiliationsData.affiliations) {
          throw new Error(affiliationsData.message ?? "No fue posible cargar las afiliaciones.");
        }
        if (!workReferencesResponse.ok || !workReferencesData.workReferences) {
          throw new Error(workReferencesData.message ?? "No fue posible cargar las referencias laborales.");
        }
        if (!relativeDeclarationsResponse.ok || !relativeDeclarationsData.relativeDeclarations) {
          throw new Error(relativeDeclarationsData.message ?? "No fue posible cargar las declaraciones familiares.");
        }
        if (!auditActivitiesResponse.ok || !auditActivitiesData.auditActivities) {
          throw new Error(auditActivitiesData.message ?? "No fue posible cargar las actividades de auditoría.");
        }
        setAcademicGrades(academicData.academicGrades);
        setLanguageSkills(languagesData.languageSkills);
        setCurrentJob(currentJobData.currentJob);
        setProfessionalExperiences(professionalData.professionalExperiences);
        setTeachingExperiences(teachingData.teachingExperiences);
        setCoursesTaught(coursesData.coursesTaught);
        setPublications(publicationsData.publications);
        setDistinctions(distinctionsData.distinctions);
        setAffiliations(affiliationsData.affiliations);
        setWorkReferences(workReferencesData.workReferences);
        setRelativeDeclarations(relativeDeclarationsData.relativeDeclarations);
        setAuditActivities(auditActivitiesData.auditActivities);
      } else {
        setAcademicGrades([]);
        setLanguageSkills([]);
        setCurrentJob(null);
        setProfessionalExperiences([]);
        setTeachingExperiences([]);
        setCoursesTaught([]);
        setPublications([]);
        setDistinctions([]);
        setAffiliations([]);
        setWorkReferences([]);
        setRelativeDeclarations([]);
        setAuditActivities([]);
      }
      const postulationsData =
        (await postulationsResponse.json()) as PostulationsResponse;
      setCandidate({ ...candidateData.candidate, documents: documentsData.documents });
      setResumes(orderedResumes);
      setPostulations(
        postulationsData.postulations.filter(
          (item) => normalize(item.candidateName) === normalize(candidateData.candidate!.name),
        ),
      );
    } catch (loadError) {
      setError(loadError instanceof Error ? loadError.message : "No fue posible cargar el perfil.");
    } finally {
      setLoading(false);
    }
  }, [params.id]);

  useEffect(() => {
    void load();
  }, [load]);

  const currentResume = useMemo(
    () => resumes.reduce<CandidateResume | null>(
      (current, resume) => !current || resume.version > current.version ? resume : current,
      null,
    ),
    [resumes],
  );

  const completion = useMemo<ProfileCompletion>(() => {
    if (!candidate) return { percentage: 0, items: [] };

    const personal = candidate.personalData;
    const personalChecks = [
      personal?.names || candidate.name,
      personal?.firstLastName,
      personal?.documentType && candidate.documentNumber,
      personal?.birthdate,
      personal?.nationality,
      candidate.email || personal?.cellphone || candidate.phone,
      candidate.address,
      personal?.gender && personal?.maritalStatus,
    ];
    const personalCompleted = personalChecks.filter((value) => Boolean(value?.trim())).length;
    const hasExperience = Boolean(
      currentJob
      || professionalExperiences.length
      || teachingExperiences.length
      || coursesTaught.length,
    );
    const hasComplementaryInformation = Boolean(
      publications.length
      || distinctions.length
      || affiliations.length
      || workReferences.length
      || relativeDeclarations.length
      || auditActivities.length,
    );
    const weightedItems: Array<ProfileCompletionItem & { weight: number }> = [
      { label: "Datos personales", completed: personalCompleted, total: personalChecks.length, weight: 40, target: "personal" },
      { label: "Hoja de vida", completed: currentResume ? 1 : 0, total: 1, weight: 10, target: "resumes" },
      { label: "Formación", completed: academicGrades.length ? 1 : 0, total: 1, weight: 15, target: "formation" },
      { label: "Idiomas", completed: languageSkills.length ? 1 : 0, total: 1, weight: 10, target: "formation" },
      { label: "Experiencia", completed: hasExperience ? 1 : 0, total: 1, weight: 15, target: "experience" },
      { label: "Información adicional", completed: hasComplementaryInformation ? 1 : 0, total: 1, weight: 5, target: "recognition" },
      { label: "Documentos", completed: candidate.documents.length ? 1 : 0, total: 1, weight: 5, target: "documents" },
    ];

    return {
      percentage: Math.round(weightedItems.reduce(
        (total, item) => total + (item.completed / item.total) * item.weight,
        0,
      )),
      items: weightedItems.map(({ label, completed, total, target }) => ({ label, completed, total, target })),
    };
  }, [
    academicGrades.length,
    affiliations.length,
    auditActivities.length,
    candidate,
    coursesTaught.length,
    currentJob,
    currentResume,
    distinctions.length,
    languageSkills.length,
    professionalExperiences.length,
    publications.length,
    relativeDeclarations.length,
    teachingExperiences.length,
    workReferences.length,
  ]);

  function navigateToCompletionTarget(target: ProfileCompletionTarget) {
    if (target === "personal") {
      setTab("profile");
      setEditing(true);
      return;
    }
    if (target === "resumes" || target === "documents") {
      setTab(target);
      return;
    }

    setTab("profile");
    setCurriculumView(target);
  }

  async function updateCandidate(updates: CandidateUpdatePayload) {
    setSaving(true);
    try {
      const response = await fetch(`/api/candidates/${params.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(updates),
      });
      const data = (await response.json()) as { candidate?: Candidate; message?: string };
      if (!response.ok || !data.candidate) throw new Error(data.message ?? "No fue posible guardar.");
      setCandidate(data.candidate);
      setEditing(false);
      setToast({ type: "success", text: "Perfil actualizado correctamente." });
    } catch (saveError) {
      setToast({ type: "error", text: saveError instanceof Error ? saveError.message : "No fue posible guardar." });
    } finally {
      setSaving(false);
    }
  }

  async function addDocuments(items: Array<{ file: File; type: CandidateDocument["type"] }>) {
    setSaving(true);
    try {
      const body = new FormData();
      items.forEach((item) => {
        body.append("files", item.file);
        body.append("types", item.type);
      });
      const response = await fetch(`/api/candidates/${params.id}/documents`, {
        method: "POST",
        body,
      });
      const data = (await response.json()) as { documents?: CandidateDocument[]; message?: string };
      if (!response.ok || !data.documents) throw new Error(data.message ?? "No fue posible adjuntar los documentos.");
      setCandidate((current) => current ? { ...current, documents: [...data.documents!, ...current.documents] } : current);
      setUploading(false);
      setToast({ type: "success", text: `${data.documents.length} ${data.documents.length === 1 ? "documento adjuntado" : "documentos adjuntados"} correctamente.` });
    } catch (uploadError) {
      const message = uploadError instanceof Error ? uploadError.message : "No fue posible adjuntar.";
      setToast({ type: "error", text: message });
      throw new Error(message);
    } finally {
      setSaving(false);
    }
  }

  async function handleResumeImported(resume: CandidateResume, manualEntry: boolean, postulation: Postulation | null) {
    setResumes((current) => [resume, ...current].sort((a, b) => b.version - a.version));
    setAcademicGrades([]);
    setLanguageSkills([]);
    setCurrentJob(null);
    setProfessionalExperiences([]);
    setTeachingExperiences([]);
    setCoursesTaught([]);
    setPublications([]);
    setDistinctions([]);
    setAffiliations([]);
    setWorkReferences([]);
    setRelativeDeclarations([]);
    setAuditActivities([]);
    if (postulation) setPostulations((current) => [postulation, ...current.filter((item) => item.id !== postulation.id)]);
    setCreatingResume(false);
    setToast({
      type: resume.extractionStatus === "partial" ? "warning" : "success",
      text: `${manualEntry
        ? `Hoja de vida registrada manualmente con ${resume.extractedRecords} registros.`
        : `Hoja de vida importada: ${resume.extractedRecords} registros confirmados${resume.extractionStatus === "partial" ? ". Se conservaron las advertencias de extracción." : "."}`}${postulation ? ` Postulación creada en ${postulation.convocatoryTitle}.` : ""}`,
    });
  }

  async function updateResume(payload: ResumeFormPayload) {
    if (!editingResume) return;
    setSaving(true);
    try {
      const response = await fetch(`/api/resumes/${editingResume.id}`, {
        method: "PUT",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await response.json()) as { resume?: CandidateResume; message?: string };
      if (!response.ok || !data.resume) {
        throw new Error(data.message ?? "No fue posible actualizar la hoja de vida.");
      }
      setResumes((current) => current.map((item) => item.id === editingResume.id ? data.resume! : item));
      setEditingResume(null);
      setToast({ type: "success", text: "Hoja de vida actualizada correctamente." });
    } catch (resumeError) {
      setToast({ type: "error", text: resumeError instanceof Error ? resumeError.message : "No fue posible actualizar la hoja de vida." });
    } finally {
      setSaving(false);
    }
  }

  async function deleteResume() {
    if (!resumeDeleteTarget) return;
    setSaving(true);
    try {
      const response = await fetch(`/api/resumes/${resumeDeleteTarget.id}`, { method: "DELETE" });
      if (!response.ok) {
        const data = await response.json().catch(() => null) as { message?: string } | null;
        throw new Error(data?.message ?? "No fue posible eliminar la hoja de vida.");
      }
      setResumeDeleteTarget(null);
      await load();
      setToast({ type: "success", text: "Hoja de vida eliminada correctamente." });
    } catch (resumeError) {
      setToast({ type: "error", text: resumeError instanceof Error ? resumeError.message : "No fue posible eliminar la hoja de vida." });
    } finally {
      setSaving(false);
    }
  }

  async function saveAcademicGrade(payload: AcademicGradePayload) {
    if (!currentResume) return;
    const editingGrade = editingAcademicGrade;
    setSaving(true);
    try {
      const response = await fetch(
        editingGrade
          ? `/api/academic-grades/${editingGrade.id}`
          : `/api/resumes/${currentResume.id}/academic-grades`, {
        method: editingGrade ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await response.json()) as {
        academicGrade?: AcademicGrade;
        message?: string;
      };
      if (!response.ok || !data.academicGrade) {
        throw new Error(data.message ?? "No fue posible registrar la formación académica.");
      }
      setAcademicGrades((current) => editingGrade
        ? current.map((item) => item.id === editingGrade.id ? data.academicGrade! : item)
        : [data.academicGrade!, ...current]);
      setCreatingAcademicGrade(false);
      setEditingAcademicGrade(null);
      setToast({ type: "success", text: editingGrade ? "Formación académica actualizada." : "Formación académica registrada." });
    } catch (academicError) {
      setToast({ type: "error", text: academicError instanceof Error ? academicError.message : "No fue posible registrar la formación académica." });
    } finally {
      setSaving(false);
    }
  }

  async function saveLanguageSkill(payload: LanguageSkillPayload) {
    if (!currentResume) return;
    const editingLanguage = editingLanguageSkill;
    setSaving(true);
    try {
      const response = await fetch(
        editingLanguage
          ? `/api/language-skills/${editingLanguage.id}`
          : `/api/resumes/${currentResume.id}/language-skills`, {
        method: editingLanguage ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await response.json()) as {
        languageSkill?: LanguageSkill;
        message?: string;
      };
      if (!response.ok || !data.languageSkill) {
        throw new Error(data.message ?? "No fue posible registrar el idioma.");
      }
      setLanguageSkills((current) => editingLanguage
        ? current.map((item) => item.id === editingLanguage.id ? data.languageSkill! : item)
        : [data.languageSkill!, ...current]);
      setCreatingLanguageSkill(false);
      setEditingLanguageSkill(null);
      setToast({ type: "success", text: editingLanguage ? "Idioma actualizado correctamente." : "Idioma registrado correctamente." });
    } catch (languageError) {
      setToast({ type: "error", text: languageError instanceof Error ? languageError.message : "No fue posible registrar el idioma." });
    } finally {
      setSaving(false);
    }
  }

  async function saveCurrentJob(payload: CurrentJobPayload) {
    if (!currentResume) return;
    setSaving(true);
    try {
      const response = await fetch(`/api/resumes/${currentResume.id}/current-job`, {
        method: currentJob ? "PUT" : "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify(payload),
      });
      const data = (await response.json()) as {
        currentJob?: CurrentJob;
        message?: string;
      };
      if (!response.ok || !data.currentJob) {
        throw new Error(data.message ?? "No fue posible guardar el trabajo actual.");
      }
      setCurrentJob(data.currentJob);
      setEditingCurrentJob(false);
      setToast({ type: "success", text: "Trabajo actual guardado correctamente." });
    } catch (currentJobError) {
      setToast({
        type: "error",
        text: currentJobError instanceof Error
          ? currentJobError.message
          : "No fue posible guardar el trabajo actual.",
      });
    } finally {
      setSaving(false);
    }
  }

  async function saveProfessionalExperience(payload: ProfessionalExperiencePayload) {
    if (!currentResume) return;
    const editingExperience = editingProfessionalExperience;
    setSaving(true);
    try {
      const response = await fetch(
        editingExperience
          ? `/api/professional-experiences/${editingExperience.id}`
          : `/api/resumes/${currentResume.id}/professional-experiences`,
        {
          method: editingExperience ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        },
      );
      const data = (await response.json()) as {
        professionalExperience?: ProfessionalExperience;
        message?: string;
      };
      if (!response.ok || !data.professionalExperience) {
        throw new Error(data.message ?? "No fue posible registrar la experiencia profesional.");
      }
      setProfessionalExperiences((current) => editingExperience
        ? current.map((item) => item.id === editingExperience.id ? data.professionalExperience! : item)
        : [data.professionalExperience!, ...current]);
      setCreatingProfessionalExperience(false);
      setEditingProfessionalExperience(null);
      setToast({ type: "success", text: editingExperience ? "Experiencia profesional actualizada." : "Experiencia profesional registrada." });
    } catch (experienceError) {
      setToast({
        type: "error",
        text: experienceError instanceof Error
          ? experienceError.message
          : "No fue posible registrar la experiencia profesional.",
      });
    } finally {
      setSaving(false);
    }
  }

  async function saveTeachingExperience(payload: TeachingExperiencePayload) {
    if (!currentResume) return;
    const editingExperience = editingTeachingExperience;
    setSaving(true);
    try {
      const response = await fetch(
        editingExperience
          ? `/api/teaching-experiences/${editingExperience.id}`
          : `/api/resumes/${currentResume.id}/teaching-experiences`,
        {
          method: editingExperience ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        },
      );
      const data = (await response.json()) as {
        teachingExperience?: TeachingExperience;
        message?: string;
      };
      if (!response.ok || !data.teachingExperience) {
        throw new Error(data.message ?? "No fue posible registrar la experiencia docente.");
      }
      setTeachingExperiences((current) => editingExperience
        ? current.map((item) => item.id === editingExperience.id ? data.teachingExperience! : item)
        : [data.teachingExperience!, ...current]);
      setCreatingTeachingExperience(false);
      setEditingTeachingExperience(null);
      setToast({ type: "success", text: editingExperience ? "Experiencia docente actualizada." : "Experiencia docente registrada." });
    } catch (experienceError) {
      setToast({
        type: "error",
        text: experienceError instanceof Error
          ? experienceError.message
          : "No fue posible registrar la experiencia docente.",
      });
    } finally {
      setSaving(false);
    }
  }

  async function saveCourseTaught(payload: CourseTaughtPayload) {
    if (!currentResume) return;
    const editingCourse = editingCourseTaught;
    setSaving(true);
    try {
      const response = await fetch(
        editingCourse
          ? `/api/courses-taught/${editingCourse.id}`
          : `/api/resumes/${currentResume.id}/courses-taught`,
        {
          method: editingCourse ? "PUT" : "POST",
          headers: { "Content-Type": "application/json" },
          body: JSON.stringify(payload),
        },
      );
      const data = (await response.json()) as {
        courseTaught?: CourseTaught;
        message?: string;
      };
      if (!response.ok || !data.courseTaught) {
        throw new Error(data.message ?? "No fue posible guardar el curso dictado.");
      }
      setCoursesTaught((current) => editingCourse
        ? current.map((item) => item.id === editingCourse.id ? data.courseTaught! : item)
        : [data.courseTaught!, ...current]);
      setCreatingCourseTaught(false);
      setEditingCourseTaught(null);
      setToast({ type: "success", text: editingCourse ? "Curso actualizado correctamente." : "Curso registrado correctamente." });
    } catch (courseError) {
      setToast({ type: "error", text: courseError instanceof Error ? courseError.message : "No fue posible guardar el curso dictado." });
    } finally {
      setSaving(false);
    }
  }

  async function savePublication(payload: PublicationPayload) {
    if (!currentResume) return;
    const editingItem = editingPublication;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/publications/${editingItem.id}` : `/api/resumes/${currentResume.id}/publications`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { publication?: Publication; message?: string };
      if (!response.ok || !data.publication) throw new Error(data.message ?? "No fue posible guardar la publicación.");
      setPublications((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.publication! : item)
        : [data.publication!, ...current]);
      setCreatingPublication(false);
      setEditingPublication(null);
      setToast({ type: "success", text: editingItem ? "Publicación actualizada correctamente." : "Publicación registrada correctamente." });
    } catch (publicationError) {
      setToast({ type: "error", text: publicationError instanceof Error ? publicationError.message : "No fue posible guardar la publicación." });
    } finally {
      setSaving(false);
    }
  }

  async function saveDistinction(payload: DistinctionPayload) {
    if (!currentResume) return;
    const editingItem = editingDistinction;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/distinctions/${editingItem.id}` : `/api/resumes/${currentResume.id}/distinctions`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { distinction?: Distinction; message?: string };
      if (!response.ok || !data.distinction) throw new Error(data.message ?? "No fue posible guardar la distinción.");
      setDistinctions((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.distinction! : item)
        : [data.distinction!, ...current]);
      setCreatingDistinction(false);
      setEditingDistinction(null);
      setToast({ type: "success", text: editingItem ? "Distinción actualizada correctamente." : "Distinción registrada correctamente." });
    } catch (distinctionError) {
      setToast({ type: "error", text: distinctionError instanceof Error ? distinctionError.message : "No fue posible guardar la distinción." });
    } finally {
      setSaving(false);
    }
  }

  async function saveAffiliation(payload: AffiliationPayload) {
    if (!currentResume) return;
    const editingItem = editingAffiliation;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/affiliations/${editingItem.id}` : `/api/resumes/${currentResume.id}/affiliations`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { affiliation?: Affiliation; message?: string };
      if (!response.ok || !data.affiliation) throw new Error(data.message ?? "No fue posible guardar la afiliación.");
      setAffiliations((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.affiliation! : item)
        : [data.affiliation!, ...current]);
      setCreatingAffiliation(false);
      setEditingAffiliation(null);
      setToast({ type: "success", text: editingItem ? "Afiliación actualizada correctamente." : "Afiliación registrada correctamente." });
    } catch (affiliationError) {
      setToast({ type: "error", text: affiliationError instanceof Error ? affiliationError.message : "No fue posible guardar la afiliación." });
    } finally {
      setSaving(false);
    }
  }

  async function saveWorkReference(payload: WorkReferencePayload) {
    if (!currentResume) return;
    const editingItem = editingWorkReference;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/work-references/${editingItem.id}` : `/api/resumes/${currentResume.id}/work-references`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { workReference?: WorkReference; message?: string };
      if (!response.ok || !data.workReference) throw new Error(data.message ?? "No fue posible guardar la referencia laboral.");
      setWorkReferences((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.workReference! : item)
        : [data.workReference!, ...current]);
      setCreatingWorkReference(false);
      setEditingWorkReference(null);
      setToast({ type: "success", text: editingItem ? "Referencia laboral actualizada." : "Referencia laboral registrada." });
    } catch (referenceError) {
      setToast({ type: "error", text: referenceError instanceof Error ? referenceError.message : "No fue posible guardar la referencia laboral." });
    } finally {
      setSaving(false);
    }
  }

  async function saveRelativeDeclaration(payload: RelativeDeclarationPayload) {
    if (!currentResume) return;
    const editingItem = editingRelativeDeclaration;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/relative-declarations/${editingItem.id}` : `/api/resumes/${currentResume.id}/relative-declarations`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { relativeDeclaration?: RelativeDeclaration; message?: string };
      if (!response.ok || !data.relativeDeclaration) throw new Error(data.message ?? "No fue posible guardar la declaración familiar.");
      setRelativeDeclarations((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.relativeDeclaration! : item)
        : [data.relativeDeclaration!, ...current]);
      setCreatingRelativeDeclaration(false);
      setEditingRelativeDeclaration(null);
      setToast({ type: "success", text: editingItem ? "Declaración familiar actualizada." : "Declaración familiar registrada." });
    } catch (relativeError) {
      setToast({ type: "error", text: relativeError instanceof Error ? relativeError.message : "No fue posible guardar la declaración familiar." });
    } finally {
      setSaving(false);
    }
  }

  async function saveAuditActivity(payload: AuditActivityPayload) {
    if (!currentResume) return;
    const editingItem = editingAuditActivity;
    setSaving(true);
    try {
      const response = await fetch(
        editingItem ? `/api/audit-activities/${editingItem.id}` : `/api/resumes/${currentResume.id}/audit-activities`,
        { method: editingItem ? "PUT" : "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(payload) },
      );
      const data = (await response.json()) as { auditActivity?: AuditActivity; message?: string };
      if (!response.ok || !data.auditActivity) throw new Error(data.message ?? "No fue posible guardar la actividad de auditoría.");
      setAuditActivities((current) => editingItem
        ? current.map((item) => item.id === editingItem.id ? data.auditActivity! : item)
        : [data.auditActivity!, ...current]);
      setCreatingAuditActivity(false);
      setEditingAuditActivity(null);
      setToast({ type: "success", text: editingItem ? "Actividad de auditoría actualizada." : "Actividad de auditoría registrada." });
    } catch (auditError) {
      setToast({ type: "error", text: auditError instanceof Error ? auditError.message : "No fue posible guardar la actividad de auditoría." });
    } finally {
      setSaving(false);
    }
  }

  async function deleteCurriculumItem() {
    if (!deleteTarget) return;
    setSaving(true);
    const routes: Record<Exclude<CurriculumSection, "currentJob">, string> = {
      academic: "/api/academic-grades",
      language: "/api/language-skills",
      professional: "/api/professional-experiences",
      teaching: "/api/teaching-experiences",
      course: "/api/courses-taught",
      publication: "/api/publications",
      distinction: "/api/distinctions",
      affiliation: "/api/affiliations",
      reference: "/api/work-references",
      relative: "/api/relative-declarations",
      audit: "/api/audit-activities",
    };
    try {
      const deleteUrl = deleteTarget.section === "currentJob"
        ? `/api/resumes/${deleteTarget.id}/current-job`
        : `${routes[deleteTarget.section]}/${deleteTarget.id}`;
      const response = await fetch(deleteUrl, {
        method: "DELETE",
      });
      if (!response.ok) {
        const data = await response.json().catch(() => null) as { message?: string } | null;
        throw new Error(data?.message ?? "No fue posible eliminar el registro.");
      }
      if (deleteTarget.section === "academic") {
        setAcademicGrades((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "language") {
        setLanguageSkills((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "professional") {
        setProfessionalExperiences((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "teaching") {
        setTeachingExperiences((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "course") {
        setCoursesTaught((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "publication") {
        setPublications((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "distinction") {
        setDistinctions((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "affiliation") {
        setAffiliations((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "reference") {
        setWorkReferences((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "relative") {
        setRelativeDeclarations((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else if (deleteTarget.section === "audit") {
        setAuditActivities((current) => current.filter((item) => item.id !== deleteTarget.id));
      } else {
        setCurrentJob(null);
      }
      setDeleteTarget(null);
      setToast({ type: "success", text: "Registro eliminado correctamente." });
    } catch (deleteError) {
      setToast({ type: "error", text: deleteError instanceof Error ? deleteError.message : "No fue posible eliminar el registro." });
    } finally {
      setSaving(false);
    }
  }

  if (!user) return null;
  return (
    <AppShell user={user} pageTitle="Perfil del candidato">
      <Toast message={toast} onClose={() => setToast(null)} />
      <div className="mx-auto max-w-6xl">
        <button type="button" onClick={() => router.push("/home/candidates")} className="mb-4 inline-flex items-center gap-2 text-sm font-medium text-gray-500 hover:text-[var(--ucb-purple)]">← Volver a candidatos</button>
        {loading ? <TableSkeleton rows={6} /> : null}
        {!loading && error ? <ErrorState message={error} onRetry={load} /> : null}
        {!loading && candidate ? (
          <>
            <ProfileHeader
              candidate={candidate}
              completion={completion}
              onEdit={() => setEditing(true)}
              onCompletionItemClick={navigateToCompletionTarget}
            />
            <nav className="mt-5 flex gap-1 overflow-x-auto rounded-xl border border-gray-100 bg-white p-1 shadow-sm" aria-label="Secciones del perfil">
              {([['profile', 'Perfil'], ['resumes', `Hojas de vida (${resumes.length})`], ['documents', `Documentos (${candidate.documents.length})`], ['postulations', `Postulaciones (${postulations.length})`], ['activity', 'Actividad']] as Array<[Tab, string]>).map(([key, label]) => <button key={key} type="button" onClick={() => setTab(key)} className={`whitespace-nowrap rounded-lg px-4 py-2.5 text-sm font-semibold transition ${tab === key ? "bg-[var(--ucb-purple)] text-white" : "text-gray-500 hover:bg-gray-50 hover:text-gray-800"}`}>{label}</button>)}
            </nav>
            <div className="mt-5">
              {tab === "profile" ? (
                <ProfileTab
                  candidate={candidate}
                  currentResume={currentResume}
                  academicGrades={academicGrades}
                  languageSkills={languageSkills}
                  currentJob={currentJob}
                  professionalExperiences={professionalExperiences}
                  teachingExperiences={teachingExperiences}
                  coursesTaught={coursesTaught}
                  publications={publications}
                  distinctions={distinctions}
                  affiliations={affiliations}
                  workReferences={workReferences}
                  relativeDeclarations={relativeDeclarations}
                  auditActivities={auditActivities}
                  publicationTypes={publicationTypes}
                  distinctionClasses={distinctionClasses}
                  distinctionTypes={distinctionTypes}
                  auditTypes={auditTypes}
                  curriculumView={curriculumView}
                  onCurriculumViewChange={setCurriculumView}
                  onAddAcademicGrade={() => setCreatingAcademicGrade(true)}
                  onEditAcademicGrade={setEditingAcademicGrade}
                  onDeleteAcademicGrade={(item) => setDeleteTarget({ section: "academic", id: item.id, label: item.title })}
                  onAddLanguageSkill={() => setCreatingLanguageSkill(true)}
                  onEditLanguageSkill={setEditingLanguageSkill}
                  onDeleteLanguageSkill={(item) => setDeleteTarget({ section: "language", id: item.id, label: item.languageName })}
                  onEditCurrentJob={() => setEditingCurrentJob(true)}
                  onDeleteCurrentJob={() => currentResume && setDeleteTarget({ section: "currentJob", id: currentResume.id, label: `${currentJob?.positionTitle ?? "Trabajo actual"} en ${currentJob?.employerName ?? "el empleador registrado"}` })}
                  onAddProfessionalExperience={() => setCreatingProfessionalExperience(true)}
                  onEditProfessionalExperience={setEditingProfessionalExperience}
                  onDeleteProfessionalExperience={(item) => setDeleteTarget({ section: "professional", id: item.id, label: `${item.positionTitle} en ${item.workPlace}` })}
                  onAddTeachingExperience={() => setCreatingTeachingExperience(true)}
                  onEditTeachingExperience={setEditingTeachingExperience}
                  onDeleteTeachingExperience={(item) => setDeleteTarget({ section: "teaching", id: item.id, label: `${item.subject} en ${item.university}` })}
                  onAddCourseTaught={() => setCreatingCourseTaught(true)}
                  onEditCourseTaught={setEditingCourseTaught}
                  onDeleteCourseTaught={(item) => setDeleteTarget({ section: "course", id: item.id, label: item.title })}
                  onAddPublication={() => setCreatingPublication(true)}
                  onEditPublication={setEditingPublication}
                  onDeletePublication={(item) => setDeleteTarget({ section: "publication", id: item.id, label: item.title })}
                  onAddDistinction={() => setCreatingDistinction(true)}
                  onEditDistinction={setEditingDistinction}
                  onDeleteDistinction={(item) => setDeleteTarget({ section: "distinction", id: item.id, label: `${item.distinctionType} de ${item.organization}` })}
                  onAddAffiliation={() => setCreatingAffiliation(true)}
                  onEditAffiliation={setEditingAffiliation}
                  onDeleteAffiliation={(item) => setDeleteTarget({ section: "affiliation", id: item.id, label: `${item.condition} en ${item.institution}` })}
                  onAddWorkReference={() => setCreatingWorkReference(true)}
                  onEditWorkReference={setEditingWorkReference}
                  onDeleteWorkReference={(item) => setDeleteTarget({ section: "reference", id: item.id, label: item.fullName })}
                  onAddRelativeDeclaration={() => setCreatingRelativeDeclaration(true)}
                  onEditRelativeDeclaration={setEditingRelativeDeclaration}
                  onDeleteRelativeDeclaration={(item) => setDeleteTarget({ section: "relative", id: item.id, label: item.fullName })}
                  onAddAuditActivity={() => setCreatingAuditActivity(true)}
                  onEditAuditActivity={setEditingAuditActivity}
                  onDeleteAuditActivity={(item) => setDeleteTarget({ section: "audit", id: item.id, label: item.title })}
                />
              ) : null}
              {tab === "resumes" ? <ResumesTab resumes={resumes} onCreate={() => setCreatingResume(true)} onEdit={setEditingResume} onDelete={setResumeDeleteTarget} /> : null}
              {tab === "documents" ? <DocumentsTab documents={candidate.documents} onUpload={() => setUploading(true)} /> : null}
              {tab === "postulations" ? <PostulationsTab postulations={postulations} /> : null}
              {tab === "activity" ? <ActivityTab candidate={candidate} /> : null}
            </div>
          </>
        ) : null}
      </div>

      <Modal open={editing && candidate !== null} title="Editar perfil" description="Actualiza los datos principales del candidato." onClose={() => !saving && setEditing(false)} size="2xl">
        {candidate ? <CandidateForm initialValue={candidateToPayload(candidate)} saving={saving} submitLabel="Guardar cambios" onCancel={() => setEditing(false)} onSubmit={updateCandidate} /> : null}
      </Modal>
      {creatingResume ? <UploadResumeModal open fixedCandidateId={params.id} onClose={() => setCreatingResume(false)} onUploaded={async (resume, createdCandidate, manualEntry, postulation) => { void createdCandidate; await handleResumeImported(resume, manualEntry, postulation); }} /> : null}
      <Modal open={editingResume !== null} title={editingResume ? `Editar hoja de vida versión ${editingResume.version}` : "Editar hoja de vida"} description="Actualiza la fecha, el lugar y el comentario. El número de versión no cambiará." onClose={() => !saving && setEditingResume(null)} size="md">
        <ResumeForm initialValue={editingResume} saving={saving} submitLabel="Guardar cambios" onCancel={() => setEditingResume(null)} onSave={updateResume} />
      </Modal>
      <Modal open={creatingAcademicGrade || editingAcademicGrade !== null} title={editingAcademicGrade ? "Editar formación académica" : "Nueva formación académica"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingAcademicGrade(false); setEditingAcademicGrade(null); } }} size="md">
        <AcademicGradeForm initialValue={editingAcademicGrade} saving={saving} onCancel={() => { setCreatingAcademicGrade(false); setEditingAcademicGrade(null); }} onSave={saveAcademicGrade} />
      </Modal>
      <Modal open={creatingLanguageSkill || editingLanguageSkill !== null} title={editingLanguageSkill ? "Editar idioma" : "Nuevo idioma"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingLanguageSkill(false); setEditingLanguageSkill(null); } }} size="md">
        <LanguageSkillForm initialValue={editingLanguageSkill} saving={saving} onCancel={() => { setCreatingLanguageSkill(false); setEditingLanguageSkill(null); }} onSave={saveLanguageSkill} />
      </Modal>
      <Modal open={editingCurrentJob} title={currentJob ? "Editar trabajo actual" : "Registrar trabajo actual"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => !saving && setEditingCurrentJob(false)} size="md">
        <CurrentJobForm initialValue={currentJob} saving={saving} onCancel={() => setEditingCurrentJob(false)} onSave={saveCurrentJob} />
      </Modal>
      <Modal open={creatingProfessionalExperience || editingProfessionalExperience !== null} title={editingProfessionalExperience ? "Editar experiencia profesional" : "Nueva experiencia profesional"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingProfessionalExperience(false); setEditingProfessionalExperience(null); } }} size="md">
        <ProfessionalExperienceForm initialValue={editingProfessionalExperience} saving={saving} onCancel={() => { setCreatingProfessionalExperience(false); setEditingProfessionalExperience(null); }} onSave={saveProfessionalExperience} />
      </Modal>
      <Modal open={creatingTeachingExperience || editingTeachingExperience !== null} title={editingTeachingExperience ? "Editar experiencia docente" : "Nueva experiencia docente"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingTeachingExperience(false); setEditingTeachingExperience(null); } }} size="md">
        <TeachingExperienceForm initialValue={editingTeachingExperience} saving={saving} onCancel={() => { setCreatingTeachingExperience(false); setEditingTeachingExperience(null); }} onSave={saveTeachingExperience} />
      </Modal>
      <Modal open={creatingCourseTaught || editingCourseTaught !== null} title={editingCourseTaught ? "Editar curso dictado" : "Nuevo curso dictado"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingCourseTaught(false); setEditingCourseTaught(null); } }} size="md">
        <CourseTaughtForm initialValue={editingCourseTaught} saving={saving} onCancel={() => { setCreatingCourseTaught(false); setEditingCourseTaught(null); }} onSave={saveCourseTaught} />
      </Modal>
      <Modal open={creatingPublication || editingPublication !== null} title={editingPublication ? "Editar publicación" : "Nueva publicación"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingPublication(false); setEditingPublication(null); } }} size="md">
        <PublicationForm initialValue={editingPublication} publicationTypes={publicationTypes} saving={saving} onCancel={() => { setCreatingPublication(false); setEditingPublication(null); }} onSave={savePublication} />
      </Modal>
      <Modal open={creatingDistinction || editingDistinction !== null} title={editingDistinction ? "Editar distinción" : "Nueva distinción"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingDistinction(false); setEditingDistinction(null); } }} size="md">
        <DistinctionForm initialValue={editingDistinction} distinctionClasses={distinctionClasses} distinctionTypes={distinctionTypes} saving={saving} onCancel={() => { setCreatingDistinction(false); setEditingDistinction(null); }} onSave={saveDistinction} />
      </Modal>
      <Modal open={creatingAffiliation || editingAffiliation !== null} title={editingAffiliation ? "Editar afiliación" : "Nueva afiliación"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingAffiliation(false); setEditingAffiliation(null); } }} size="md">
        <AffiliationForm initialValue={editingAffiliation} saving={saving} onCancel={() => { setCreatingAffiliation(false); setEditingAffiliation(null); }} onSave={saveAffiliation} />
      </Modal>
      <Modal open={creatingWorkReference || editingWorkReference !== null} title={editingWorkReference ? "Editar referencia laboral" : "Nueva referencia laboral"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingWorkReference(false); setEditingWorkReference(null); } }} size="md">
        <WorkReferenceForm initialValue={editingWorkReference} saving={saving} onCancel={() => { setCreatingWorkReference(false); setEditingWorkReference(null); }} onSave={saveWorkReference} />
      </Modal>
      <Modal open={creatingRelativeDeclaration || editingRelativeDeclaration !== null} title={editingRelativeDeclaration ? "Editar declaración familiar" : "Nueva declaración familiar"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingRelativeDeclaration(false); setEditingRelativeDeclaration(null); } }} size="md">
        <RelativeDeclarationForm initialValue={editingRelativeDeclaration} saving={saving} onCancel={() => { setCreatingRelativeDeclaration(false); setEditingRelativeDeclaration(null); }} onSave={saveRelativeDeclaration} />
      </Modal>
      <Modal open={creatingAuditActivity || editingAuditActivity !== null} title={editingAuditActivity ? "Editar actividad de auditoría" : "Nueva actividad de auditoría"} description={currentResume ? `Datos de la hoja de vida versión ${currentResume.version}.` : undefined} onClose={() => { if (!saving) { setCreatingAuditActivity(false); setEditingAuditActivity(null); } }} size="md">
        <AuditActivityForm initialValue={editingAuditActivity} auditTypes={auditTypes} saving={saving} onCancel={() => { setCreatingAuditActivity(false); setEditingAuditActivity(null); }} onSave={saveAuditActivity} />
      </Modal>
      <Modal open={uploading} title="Adjuntar documentos de respaldo" description="Marca los respaldos presentes y selecciona los archivos que deseas guardar." onClose={() => !saving && setUploading(false)} size="lg">
        <DocumentUpload saving={saving} onCancel={() => setUploading(false)} onSave={addDocuments} />
      </Modal>
      <ConfirmDialog
        open={deleteTarget !== null}
        title="Eliminar registro curricular"
        message={deleteTarget ? `¿Estás seguro de eliminar “${deleteTarget.label}”? Esta acción no se puede deshacer.` : ""}
        confirmLabel="Eliminar"
        danger
        loading={saving}
        onConfirm={() => void deleteCurriculumItem()}
        onClose={() => { if (!saving) setDeleteTarget(null); }}
      />
      <ConfirmDialog
        open={resumeDeleteTarget !== null}
        title="Eliminar hoja de vida"
        message={resumeDeleteTarget ? `¿Estás seguro de eliminar la versión ${resumeDeleteTarget.version}? Solo se podrá eliminar si no contiene información curricular relacionada.` : ""}
        confirmLabel="Eliminar"
        danger
        loading={saving}
        onConfirm={() => void deleteResume()}
        onClose={() => { if (!saving) setResumeDeleteTarget(null); }}
      />
    </AppShell>
  );
}

function ProfileHeader({
  candidate,
  completion,
  onEdit,
  onCompletionItemClick,
}: {
  candidate: Candidate;
  completion: ProfileCompletion;
  onEdit: () => void;
  onCompletionItemClick: (target: ProfileCompletionTarget) => void;
}) {
  const initials = candidate.name.split(" ").slice(0, 2).map((part) => part[0]).join("");
  const nextItem = completion.items.find((item) => item.completed < item.total);

  return (
    <header className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
      <div className="flex flex-col justify-between gap-5 sm:flex-row sm:items-center">
        <div className="flex items-center gap-4">
          <div className="flex h-16 w-16 items-center justify-center rounded-full bg-[var(--ucb-purple)] text-xl font-bold text-white">
            {initials}
          </div>
          <div>
            <h1 className="text-2xl font-bold text-gray-900">{candidate.name}</h1>
            <p className="mt-1 text-sm text-gray-500">
              {candidate.personalData?.documentType || "Documento"} {candidate.documentNumber} · {candidate.email}
            </p>
          </div>
        </div>
        <CanWrite><Button variant="secondary" onClick={onEdit}>Editar perfil</Button></CanWrite>
      </div>

      <div className="mt-6">
        <div className="mb-2 flex items-center justify-between text-xs">
          <span className="font-semibold text-gray-600">Completitud del perfil</span>
          <span className="font-bold text-[var(--ucb-purple)]">{completion.percentage}%</span>
        </div>
        <div
          role="progressbar"
          aria-label="Completitud del perfil"
          aria-valuemin={0}
          aria-valuemax={100}
          aria-valuenow={completion.percentage}
          className="h-2 overflow-hidden rounded-full bg-gray-100"
        >
          <div
            className="h-full rounded-full bg-[var(--ucb-purple)] transition-[width] duration-300"
            style={{ width: `${completion.percentage}%` }}
          />
        </div>

        <div className="mt-4 grid grid-cols-2 gap-2 sm:grid-cols-4 lg:grid-cols-7">
          {completion.items.map((item) => {
            const complete = item.completed === item.total;
            const detail = item.total === 1
              ? (complete ? "Completo" : "Pendiente")
              : `${item.completed} de ${item.total}`;

            return (
              <button
                key={item.label}
                type="button"
                onClick={() => onCompletionItemClick(item.target)}
                aria-label={`Abrir ${item.label}: ${detail}`}
                className={`group rounded-xl border px-3 py-2 text-left transition hover:-translate-y-0.5 hover:shadow-sm focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/30 ${
                  complete
                    ? "border-emerald-100 bg-emerald-50"
                    : "border-amber-100 bg-amber-50"
                }`}
              >
                <span className="flex items-start justify-between gap-1">
                  <span className="truncate text-xs font-semibold text-gray-700" title={item.label}>{item.label}</span>
                  <span aria-hidden="true" className="text-xs text-gray-400 transition-transform group-hover:translate-x-0.5">→</span>
                </span>
                <span className={`mt-1 block text-xs font-medium ${complete ? "text-emerald-700" : "text-amber-700"}`}>
                  {detail}
                </span>
              </button>
            );
          })}
        </div>

        <p className="mt-3 text-xs text-gray-500" aria-live="polite">
          {nextItem
            ? `Siguiente paso sugerido: completar ${nextItem.label.toLowerCase()}.`
            : "El perfil contiene toda la información principal."}
        </p>
      </div>
    </header>
  );
}

function ProfileTab({
  candidate,
  currentResume,
  academicGrades,
  languageSkills,
  currentJob,
  professionalExperiences,
  teachingExperiences,
  coursesTaught,
  publications,
  distinctions,
  affiliations,
  workReferences,
  relativeDeclarations,
  auditActivities,
  publicationTypes,
  distinctionClasses,
  distinctionTypes,
  auditTypes,
  curriculumView,
  onCurriculumViewChange,
  onAddAcademicGrade,
  onEditAcademicGrade,
  onDeleteAcademicGrade,
  onAddLanguageSkill,
  onEditLanguageSkill,
  onDeleteLanguageSkill,
  onEditCurrentJob,
  onDeleteCurrentJob,
  onAddProfessionalExperience,
  onEditProfessionalExperience,
  onDeleteProfessionalExperience,
  onAddTeachingExperience,
  onEditTeachingExperience,
  onDeleteTeachingExperience,
  onAddCourseTaught,
  onEditCourseTaught,
  onDeleteCourseTaught,
  onAddPublication,
  onEditPublication,
  onDeletePublication,
  onAddDistinction,
  onEditDistinction,
  onDeleteDistinction,
  onAddAffiliation,
  onEditAffiliation,
  onDeleteAffiliation,
  onAddWorkReference,
  onEditWorkReference,
  onDeleteWorkReference,
  onAddRelativeDeclaration,
  onEditRelativeDeclaration,
  onDeleteRelativeDeclaration,
  onAddAuditActivity,
  onEditAuditActivity,
  onDeleteAuditActivity,
}: {
  candidate: Candidate;
  currentResume: CandidateResume | null;
  academicGrades: AcademicGrade[];
  languageSkills: LanguageSkill[];
  currentJob: CurrentJob | null;
  professionalExperiences: ProfessionalExperience[];
  teachingExperiences: TeachingExperience[];
  coursesTaught: CourseTaught[];
  publications: Publication[];
  distinctions: Distinction[];
  affiliations: Affiliation[];
  workReferences: WorkReference[];
  relativeDeclarations: RelativeDeclaration[];
  auditActivities: AuditActivity[];
  publicationTypes: CatalogOption[];
  distinctionClasses: CatalogOption[];
  distinctionTypes: CatalogOption[];
  auditTypes: CatalogOption[];
  curriculumView: CurriculumView;
  onCurriculumViewChange: (view: CurriculumView) => void;
  onAddAcademicGrade: () => void;
  onEditAcademicGrade: (item: AcademicGrade) => void;
  onDeleteAcademicGrade: (item: AcademicGrade) => void;
  onAddLanguageSkill: () => void;
  onEditLanguageSkill: (item: LanguageSkill) => void;
  onDeleteLanguageSkill: (item: LanguageSkill) => void;
  onEditCurrentJob: () => void;
  onDeleteCurrentJob: () => void;
  onAddProfessionalExperience: () => void;
  onEditProfessionalExperience: (item: ProfessionalExperience) => void;
  onDeleteProfessionalExperience: (item: ProfessionalExperience) => void;
  onAddTeachingExperience: () => void;
  onEditTeachingExperience: (item: TeachingExperience) => void;
  onDeleteTeachingExperience: (item: TeachingExperience) => void;
  onAddCourseTaught: () => void;
  onEditCourseTaught: (item: CourseTaught) => void;
  onDeleteCourseTaught: (item: CourseTaught) => void;
  onAddPublication: () => void;
  onEditPublication: (item: Publication) => void;
  onDeletePublication: (item: Publication) => void;
  onAddDistinction: () => void;
  onEditDistinction: (item: Distinction) => void;
  onDeleteDistinction: (item: Distinction) => void;
  onAddAffiliation: () => void;
  onEditAffiliation: (item: Affiliation) => void;
  onDeleteAffiliation: (item: Affiliation) => void;
  onAddWorkReference: () => void;
  onEditWorkReference: (item: WorkReference) => void;
  onDeleteWorkReference: (item: WorkReference) => void;
  onAddRelativeDeclaration: () => void;
  onEditRelativeDeclaration: (item: RelativeDeclaration) => void;
  onDeleteRelativeDeclaration: (item: RelativeDeclaration) => void;
  onAddAuditActivity: () => void;
  onEditAuditActivity: (item: AuditActivity) => void;
  onDeleteAuditActivity: (item: AuditActivity) => void;
}) {
  const curriculumViews: Array<{ id: CurriculumView; label: string; count: number }> = [
    { id: "formation", label: "Formación", count: academicGrades.length + languageSkills.length },
    {
      id: "experience",
      label: "Experiencia",
      count: (currentJob ? 1 : 0) + professionalExperiences.length + teachingExperiences.length + coursesTaught.length,
    },
    {
      id: "recognition",
      label: "Reconocimientos",
      count: publications.length + distinctions.length + auditActivities.length,
    },
    {
      id: "relations",
      label: "Vínculos",
      count: affiliations.length + workReferences.length + relativeDeclarations.length,
    },
  ];

  return (
    <div className="grid grid-cols-1 gap-5 lg:grid-cols-3">
      <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
        <h2 className="font-bold text-gray-900">Información personal</h2>
        <dl className="mt-5 space-y-4">
          <Info label="Correo" value={candidate.email} />
          <Info label="Teléfono" value={candidate.phone} />
          <Info label="Dirección" value={candidate.address} />
          <Info label="Fecha de nacimiento" value={candidate.personalData?.birthdate ?? ""} />
          <Info label="Nacionalidad" value={candidate.personalData?.nationality ?? ""} />
        </dl>
        <p className="mt-7 text-xs text-gray-400">
          {currentResume
            ? `Datos curriculares de la versión ${currentResume.version}.`
            : "Crea una hoja de vida para registrar datos curriculares."}
        </p>
      </section>

      <div className="space-y-5 lg:col-span-2">
        <nav
          aria-label="Secciones de la hoja de vida"
          className="grid grid-cols-2 gap-2 rounded-2xl border border-gray-100 bg-white p-2 shadow-sm sm:grid-cols-4"
        >
          {curriculumViews.map((view) => {
            const selected = curriculumView === view.id;

            return (
              <button
                key={view.id}
                type="button"
                aria-pressed={selected}
                onClick={() => onCurriculumViewChange(view.id)}
                className={`flex min-h-11 items-center justify-center gap-2 rounded-xl px-3 py-2 text-sm font-semibold transition-colors ${
                  selected
                    ? "bg-[var(--ucb-purple)] text-white shadow-sm"
                    : "text-gray-600 hover:bg-purple-50 hover:text-[var(--ucb-purple)]"
                }`}
              >
                <span>{view.label}</span>
                <span
                  className={`rounded-full px-2 py-0.5 text-xs ${
                    selected ? "bg-white/20 text-white" : "bg-gray-100 text-gray-500"
                  }`}
                >
                  {view.count}
                </span>
              </button>
            );
          })}
        </nav>

        {curriculumView === "formation" ? (
          <>
        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Formación académica</h2>
            <CanWrite><Button size="sm" onClick={onAddAcademicGrade} disabled={!currentResume}>
              Añadir formación
            </Button></CanWrite>
          </div>
          {academicGrades.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume
                ? "Esta versión todavía no tiene formación registrada."
                : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 space-y-5">
              {academicGrades.map((item) => (
                <div key={item.id} className="flex justify-between gap-4 border-l-2 border-purple-100 pl-4">
                  <div>
                    <p className="font-semibold text-gray-800">{item.title}</p>
                    <p className="mt-1 text-sm text-gray-500">{item.institution}</p>
                    <p className="mt-1 text-xs text-gray-400">
                      {item.grade} · {formatApiMonthForDisplay(item.graduationDate)}
                    </p>
                    <p className={`mt-2 inline-flex rounded-full px-2.5 py-1 text-xs font-semibold ${item.classificationStatus === "pending_review" ? "bg-amber-50 text-amber-700" : "bg-purple-50 text-purple-700"}`}>
                      {academicClassificationLabel(item)}
                      {item.classificationStatus === "inferred" ? " · inferido, revisar" : item.classificationStatus === "confirmed" ? " · confirmado" : " · pendiente de clasificación"}
                    </p>
                  </div>
                  <CurriculumActions onEdit={() => onEditAcademicGrade(item)} onDelete={() => onDeleteAcademicGrade(item)} />
                </div>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Idiomas</h2>
            <CanWrite><Button size="sm" onClick={onAddLanguageSkill} disabled={!currentResume}>
              Añadir idioma
            </Button></CanWrite>
          </div>
          {languageSkills.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume
                ? "Esta versión todavía no tiene idiomas registrados."
                : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {languageSkills.map((item) => (
                <article key={item.id} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <h3 className="font-semibold text-gray-800">{item.languageName}</h3>
                    <CurriculumActions onEdit={() => onEditLanguageSkill(item)} onDelete={() => onDeleteLanguageSkill(item)} />
                  </div>
                  <dl className="mt-3 grid grid-cols-3 gap-2 text-xs">
                    <Info label="Lectura" value={item.readingLevel} />
                    <Info label="Escritura" value={item.writingLevel} />
                    <Info label="Oral" value={item.speakingLevel} />
                  </dl>
                </article>
              ))}
            </div>
          )}
        </section>

          </>
        ) : null}

        {curriculumView === "experience" ? (
          <>
        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Trabajo actual</h2>
            {currentJob ? (
              <CurriculumActions onEdit={onEditCurrentJob} onDelete={onDeleteCurrentJob} />
            ) : (
              <CanWrite><Button size="sm" variant="secondary" onClick={onEditCurrentJob} disabled={!currentResume}>
                Registrar
              </Button></CanWrite>
            )}
          </div>
          {currentJob ? (
            <div className="mt-5">
              <p className="font-semibold text-gray-800">{currentJob.positionTitle}</p>
              <p className="mt-1 text-sm text-gray-500">{currentJob.employerName}</p>
              <dl className="mt-4 grid gap-4 sm:grid-cols-2">
                <Info label="Desde" value={formatApiDateForDisplay(currentJob.incorporationDate)} />
                <Info label="Teléfono de oficina" value={currentJob.officeTelephone} />
                <div className="sm:col-span-2">
                  <Info label="Dirección de oficina" value={currentJob.officeAddress} />
                </div>
              </dl>
            </div>
          ) : (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume
                ? "Esta versión todavía no tiene un trabajo actual registrado."
                : "Primero debes crear una hoja de vida."}
            </p>
          )}
        </section>

        <ExperienceSection
          title="Experiencia profesional"
          emptyMessage={currentResume
            ? "Esta versión todavía no tiene experiencia profesional."
            : "Primero debes crear una hoja de vida."}
          buttonLabel="Añadir experiencia"
          disabled={!currentResume}
          onAdd={onAddProfessionalExperience}
        >
          {professionalExperiences.map((item) => (
            <ExperienceItem
              key={item.id}
              title={item.positionTitle}
              organization={item.workPlace}
              startDate={item.startDate}
              endDate={item.endDate}
              detail={item.professionalStartDate
                ? `Inicio profesional: ${formatApiYearForDisplay(item.professionalStartDate)}`
                : undefined}
              onEdit={() => onEditProfessionalExperience(item)}
              onDelete={() => onDeleteProfessionalExperience(item)}
            />
          ))}
        </ExperienceSection>

        <ExperienceSection
          title="Experiencia docente"
          emptyMessage={currentResume
            ? "Esta versión todavía no tiene experiencia docente."
            : "Primero debes crear una hoja de vida."}
          buttonLabel="Añadir docencia"
          disabled={!currentResume}
          onAdd={onAddTeachingExperience}
        >
          {teachingExperiences.map((item) => (
            <ExperienceItem
              key={item.id}
              title={item.subject}
              organization={item.university}
              startDate={item.startDate}
              endDate={item.endDate}
              detail={item.ucbTeachingStartDate
                ? `Docencia UCB desde: ${formatApiYearForDisplay(item.ucbTeachingStartDate)}`
                : item.teachingStartDate
                  ? `Docencia desde: ${formatApiYearForDisplay(item.teachingStartDate)}`
                  : undefined}
              onEdit={() => onEditTeachingExperience(item)}
              onDelete={() => onDeleteTeachingExperience(item)}
            />
          ))}
        </ExperienceSection>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Cursos dictados</h2>
            <CanWrite><Button size="sm" onClick={onAddCourseTaught} disabled={!currentResume}>Añadir curso</Button></CanWrite>
          </div>
          {coursesTaught.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene cursos dictados." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {coursesTaught.map((item) => (
                <article key={item.id} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-gray-800">{item.title}</h3>
                      <p className="mt-1 text-sm text-gray-500">{item.institution}</p>
                    </div>
                    <CurriculumActions onEdit={() => onEditCourseTaught(item)} onDelete={() => onDeleteCourseTaught(item)} />
                  </div>
                  <p className="mt-3 text-xs text-gray-400">
                    {formatPlaceCountry(item.city, item.country) || "Lugar no especificado"}
                  </p>
                </article>
              ))}
            </div>
          )}
        </section>

          </>
        ) : null}

        {curriculumView === "recognition" ? (
          <>
        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Publicaciones</h2>
            <CanWrite><Button size="sm" onClick={onAddPublication} disabled={!currentResume || publicationTypes.length === 0}>
              Añadir publicación
            </Button></CanWrite>
          </div>
          {publications.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene publicaciones." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 space-y-5">
              {publications.map((item) => (
                <article key={item.id} className="flex justify-between gap-4 border-l-2 border-purple-100 pl-4">
                  <div>
                    <p className="font-semibold text-gray-800">{item.title}</p>
                    <p className="mt-1 text-sm text-gray-500">{item.publicationType}</p>
                    <p className="mt-1 text-xs text-gray-400">
                      {formatApiMonthForDisplay(item.publicationDate)}{item.publicationPlace ? ` · ${item.publicationPlace}` : ""}
                    </p>
                  </div>
                  <CurriculumActions onEdit={() => onEditPublication(item)} onDelete={() => onDeletePublication(item)} />
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Distinciones</h2>
            <CanWrite><Button size="sm" onClick={onAddDistinction} disabled={!currentResume || distinctionClasses.length === 0 || distinctionTypes.length === 0}>
              Añadir distinción
            </Button></CanWrite>
          </div>
          {distinctions.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene distinciones." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {distinctions.map((item) => (
                <article key={item.id} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-gray-800">{item.distinctionType}</h3>
                      <p className="mt-1 text-sm text-gray-500">{item.organization}</p>
                    </div>
                    <CurriculumActions onEdit={() => onEditDistinction(item)} onDelete={() => onDeleteDistinction(item)} />
                  </div>
                  <p className="mt-3 text-xs text-gray-400">{item.distinctionClass}</p>
                  <p className="mt-1 text-xs text-gray-400">
                    {formatApiMonthForDisplay(item.distinctionDate)}{item.place ? ` · ${item.place}` : ""}
                  </p>
                </article>
              ))}
            </div>
          )}
        </section>

          </>
        ) : null}

        {curriculumView === "relations" ? (
          <>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Afiliaciones profesionales</h2>
            <CanWrite><Button size="sm" onClick={onAddAffiliation} disabled={!currentResume}>Añadir afiliación</Button></CanWrite>
          </div>
          {affiliations.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene afiliaciones." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 space-y-5">
              {affiliations.map((item) => (
                <article key={item.id} className="flex justify-between gap-4 border-l-2 border-purple-100 pl-4">
                  <div>
                    <p className="font-semibold text-gray-800">{item.institution}</p>
                    <p className="mt-1 text-sm text-gray-500">{item.condition}</p>
                    <p className="mt-1 text-xs text-gray-400">Desde {formatApiMonthForDisplay(item.date)}</p>
                  </div>
                  <CurriculumActions onEdit={() => onEditAffiliation(item)} onDelete={() => onDeleteAffiliation(item)} />
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Referencias laborales</h2>
            <CanWrite><Button size="sm" onClick={onAddWorkReference} disabled={!currentResume}>Añadir referencia</Button></CanWrite>
          </div>
          {workReferences.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene referencias laborales." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {workReferences.map((item) => (
                <article key={item.id} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-gray-800">{item.fullName}</h3>
                      <p className="mt-1 text-sm text-gray-500">{[item.positionTitle, item.institution].filter(Boolean).join(" · ") || "Sin cargo especificado"}</p>
                    </div>
                    <CurriculumActions onEdit={() => onEditWorkReference(item)} onDelete={() => onDeleteWorkReference(item)} />
                  </div>
                  {item.employmentRelationship ? <p className="mt-3 text-xs text-gray-400">Relación: {item.employmentRelationship}</p> : null}
                  <p className="mt-1 text-xs text-gray-400">{[item.phone, item.email].filter(Boolean).join(" · ") || "Sin datos de contacto"}</p>
                </article>
              ))}
            </div>
          )}
        </section>

        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Declaraciones familiares</h2>
            <CanWrite><Button size="sm" onClick={onAddRelativeDeclaration} disabled={!currentResume}>Añadir declaración</Button></CanWrite>
          </div>
          {relativeDeclarations.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene declaraciones familiares." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 grid gap-3 sm:grid-cols-2">
              {relativeDeclarations.map((item) => (
                <article key={item.id} className="rounded-xl border border-gray-100 p-4">
                  <div className="flex items-start justify-between gap-3">
                    <div>
                      <h3 className="font-semibold text-gray-800">{item.fullName}</h3>
                      <p className="mt-1 text-sm text-gray-500">{item.positionTitle || "Cargo no especificado"}</p>
                    </div>
                    <CurriculumActions onEdit={() => onEditRelativeDeclaration(item)} onDelete={() => onDeleteRelativeDeclaration(item)} />
                  </div>
                  <p className="mt-3 text-xs text-gray-400">{item.entryYear ? `Año de ingreso: ${item.entryYear}` : "Año de ingreso no especificado"}</p>
                </article>
              ))}
            </div>
          )}
        </section>

          </>
        ) : null}

        {curriculumView === "recognition" ? (
        <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
          <div className="flex items-center justify-between gap-3">
            <h2 className="font-bold text-gray-900">Auditorías y consultorías</h2>
            <CanWrite><Button size="sm" onClick={onAddAuditActivity} disabled={!currentResume || auditTypes.length === 0}>Añadir actividad</Button></CanWrite>
          </div>
          {auditActivities.length === 0 ? (
            <p className="mt-5 text-sm text-gray-400">
              {currentResume ? "Esta versión todavía no tiene actividades de auditoría o consultoría." : "Primero debes crear una hoja de vida."}
            </p>
          ) : (
            <div className="mt-5 space-y-5">
              {auditActivities.map((item) => (
                <article key={item.id} className="flex justify-between gap-4 border-l-2 border-purple-100 pl-4">
                  <div>
                    <p className="font-semibold text-gray-800">{item.title}</p>
                    <p className="mt-1 text-sm text-gray-500">{item.contractingOrganization}</p>
                    <p className="mt-1 text-xs text-gray-400">{item.auditType} · {formatApiMonthForDisplay(item.activityDate)}</p>
                  </div>
                  <CurriculumActions onEdit={() => onEditAuditActivity(item)} onDelete={() => onDeleteAuditActivity(item)} />
                </article>
              ))}
            </div>
          )}
        </section>
        ) : null}
      </div>
    </div>
  );
}

function ExperienceSection({
  title,
  emptyMessage,
  buttonLabel,
  disabled,
  onAdd,
  children,
}: {
  title: string;
  emptyMessage: string;
  buttonLabel: string;
  disabled: boolean;
  onAdd: () => void;
  children: ReactNode;
}) {
  const hasItems = Array.isArray(children) ? children.length > 0 : Boolean(children);
  return (
    <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
      <div className="flex items-center justify-between gap-3">
        <h2 className="font-bold text-gray-900">{title}</h2>
        <CanWrite><Button size="sm" onClick={onAdd} disabled={disabled}>{buttonLabel}</Button></CanWrite>
      </div>
      {hasItems ? <div className="mt-5 space-y-5">{children}</div> : (
        <p className="mt-5 text-sm text-gray-400">{emptyMessage}</p>
      )}
    </section>
  );
}

function ExperienceItem({
  title,
  organization,
  startDate,
  endDate,
  detail,
  onEdit,
  onDelete,
}: {
  title: string;
  organization: string;
  startDate: string;
  endDate: string | null;
  detail?: string;
  onEdit: () => void;
  onDelete: () => void;
}) {
  return (
    <article className="flex justify-between gap-4 border-l-2 border-purple-100 pl-4">
      <div>
        <p className="font-semibold text-gray-800">{title}</p>
        <p className="mt-1 text-sm text-gray-500">{organization}</p>
        <p className="mt-1 text-xs text-gray-400">
          {formatApiMonthForDisplay(startDate)} — {endDate ? formatApiMonthForDisplay(endDate) : "Actualidad"}
        </p>
        {detail ? <p className="mt-1 text-xs text-gray-400">{detail}</p> : null}
      </div>
      <CurriculumActions onEdit={onEdit} onDelete={onDelete} />
    </article>
  );
}

function CurriculumActions({ onEdit, onDelete }: { onEdit: () => void; onDelete: () => void }) {
  return (
    <CanWrite><div className="flex shrink-0 gap-2">
      <button type="button" onClick={onEdit} className="text-xs font-semibold text-[var(--ucb-purple)] hover:underline">
        Editar
      </button>
      <button type="button" onClick={onDelete} className="text-xs font-semibold text-red-500 hover:underline">
        Eliminar
      </button>
    </div></CanWrite>
  );
}

function ResumesTab({
  resumes,
  onCreate,
  onEdit,
  onDelete,
}: {
  resumes: CandidateResume[];
  onCreate: () => void;
  onEdit: (resume: CandidateResume) => void;
  onDelete: (resume: CandidateResume) => void;
}) {
  return (
    <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h2 className="font-bold text-gray-900">Hojas de vida</h2>
          <p className="mt-1 text-sm text-gray-500">
            Historial de versiones registradas para el candidato.
          </p>
        </div>
        <CanWrite><Button onClick={onCreate}>Nueva versión</Button></CanWrite>
      </div>
      {resumes.length === 0 ? (
        <div className="mt-5">
          <EmptyState
            title="Sin hojas de vida"
            description="Registra la primera versión de la hoja de vida."
            action={<CanWrite><Button onClick={onCreate}>Crear hoja de vida</Button></CanWrite>}
          />
        </div>
      ) : (
        <div className="mt-5 divide-y divide-gray-100">
          {resumes.map((resume) => (
            <article
              key={resume.id}
              className="flex flex-col justify-between gap-3 py-4 sm:flex-row sm:items-start"
            >
              <div>
                <div className="flex items-center gap-2">
                  <h3 className="font-semibold text-gray-900">
                    Versión {resume.version}
                  </h3>
                  {resume.version === Math.max(...resumes.map((item) => item.version)) ? (
                    <span className="rounded-full bg-green-50 px-2.5 py-1 text-xs font-semibold text-green-700">
                      Actual
                    </span>
                  ) : null}
                  <span
                    title={resume.extractionWarnings || undefined}
                    className={`rounded-full px-2.5 py-1 text-xs font-semibold ${resume.extractionStatus === "processed" ? "bg-green-50 text-green-700" : resume.extractionStatus === "partial" ? "bg-amber-50 text-amber-700" : "bg-gray-100 text-gray-600"}`}
                  >
                    {resume.extractionStatus === "processed" ? "Datos extraídos" : resume.extractionStatus === "partial" ? "Requiere revisión" : "Sin procesar"}
                  </span>
                </div>
                <p className="mt-1 text-sm text-gray-500">
                  {formatApiDateForDisplay(resume.date)}
                  {resume.place ? ` · ${resume.place}` : ""}
                </p>
                {resume.comment ? (
                  <p className="mt-2 max-w-3xl text-sm text-gray-600">
                    {resume.comment}
                  </p>
                ) : null}
                {resume.extractedRecords > 0 ? <p className="mt-2 text-xs text-gray-500">{resume.extractedRecords} registros creados automáticamente.</p> : null}
                {resume.hasFile ? (
                  <div className="mt-3 flex flex-wrap items-center gap-3 text-xs">
                    <span className="font-medium text-gray-500">{resume.fileName}</span>
                    <a href={`/api/resumes/${resume.id}/file`} target="_blank" rel="noreferrer" className="font-semibold text-[var(--ucb-purple)] hover:underline">Ver PDF</a>
                    <a href={`/api/resumes/${resume.id}/file?download=true`} className="font-semibold text-[var(--ucb-purple)] hover:underline">Descargar</a>
                  </div>
                ) : <p className="mt-3 text-xs font-medium text-amber-600">Versión anterior sin archivo PDF.</p>}
              </div>
              <div className="flex flex-col items-start gap-2 sm:items-end">
                <span className="text-xs text-gray-400">
                  Registrada el {new Date(resume.createdAt).toLocaleString("es-BO")}
                </span>
                <CurriculumActions onEdit={() => onEdit(resume)} onDelete={() => onDelete(resume)} />
              </div>
            </article>
          ))}
        </div>
      )}
    </section>
  );
}

function ResumeForm({
  initialValue,
  saving,
  onCancel,
  onSave,
  submitLabel,
}: {
  initialValue: CandidateResume | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: ResumeFormPayload) => Promise<void>;
  submitLabel: string;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<CandidateResumePayload>({
    date: initialValue?.date ?? maximumDate,
    place: initialValue?.place ?? "",
    comment: initialValue?.comment ?? "",
  });
  const [file, setFile] = useState<File | null>(null);
  const [fileError, setFileError] = useState("");

  return (
    <form
      className="space-y-5"
      onSubmit={(event) => {
        event.preventDefault();
        if (!initialValue && !file) {
          setFileError("Selecciona un archivo PDF.");
          return;
        }
        void onSave({ ...form, file: file ?? undefined });
      }}
    >
      <InputField
        label="Fecha"
        type="date"
        required
        max={maximumDate}
        value={form.date}
        onChange={(event) =>
          setForm((current) => ({ ...current, date: event.target.value }))
        }
      />
      <InputField
        label="Lugar"
        maxLength={150}
        value={form.place}
        onChange={(event) =>
          setForm((current) => ({ ...current, place: event.target.value }))
        }
      />
      <TextareaField
        label="Comentario"
        rows={4}
        maxLength={5000}
        value={form.comment}
        onChange={(event) =>
          setForm((current) => ({ ...current, comment: event.target.value }))
        }
      />
      {!initialValue ? (
        <label className={`flex cursor-pointer flex-col items-center justify-center rounded-xl border-2 border-dashed px-5 py-7 text-center ${fileError ? "border-red-300 bg-red-50/40" : "border-gray-200 hover:border-[var(--ucb-purple)]"}`}>
          <span className="text-sm font-semibold text-gray-700">{file ? file.name : "Seleccionar archivo PDF"}</span>
          <span className="mt-1 text-xs text-gray-400">Formulario estándar UCB en PDF · máximo 10 MB</span>
          <input type="file" accept="application/pdf,.pdf" className="hidden" onChange={(event) => {
            const selected = event.target.files?.[0] ?? null;
            if (!selected) { setFile(null); return; }
            if (
              !selected.name.toLowerCase().endsWith(".pdf")
              || (selected.type !== "" && selected.type !== "application/pdf")
            ) {
              setFile(null); setFileError("Solo se permiten archivos PDF."); return;
            }
            if (selected.size > 10 * 1024 * 1024) {
              setFile(null); setFileError("El PDF no puede superar los 10 MB."); return;
            }
            setFile(selected); setFileError("");
          }} />
          {fileError ? <span className="mt-2 text-xs text-red-500">{fileError}</span> : null}
        </label>
      ) : null}
      <div className="flex justify-end gap-3 border-t border-gray-100 pt-4">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>
          Cancelar
        </Button>
        <Button type="submit" loading={saving}>
          {submitLabel}
        </Button>
      </div>
    </form>
  );
}

function AcademicGradeForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: AcademicGrade | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: AcademicGradePayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<AcademicGradePayload>({
    title: initialValue?.title ?? "",
    institution: initialValue?.institution ?? "",
    grade: initialValue?.grade ?? "",
    graduationDate: initialValue?.graduationDate ?? maximumDate,
    academicLevel: initialValue?.academicLevel ?? null,
    educationType: initialValue?.educationType ?? "other",
  });

  return (
    <form
      className="space-y-4"
      onSubmit={(event) => {
        event.preventDefault();
        void onSave(form);
      }}
    >
      <TextareaField label="Título obtenido" required maxLength={200} value={form.title} onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))} />
      <TextareaField label="Institución" required maxLength={200} value={form.institution} onChange={(event) => setForm((current) => ({ ...current, institution: event.target.value }))} />
      <InputField label="Grado académico" required maxLength={100} value={form.grade} onChange={(event) => setForm((current) => ({ ...current, grade: event.target.value }))} />
      <SelectField
        label="Tipo de formación"
        required
        value={form.educationType ?? "other"}
        options={[
          { value: "formal_degree", label: "Título académico formal" },
          { value: "diploma", label: "Diplomado" },
          { value: "specialization", label: "Especialización" },
          { value: "course", label: "Curso o taller" },
          { value: "certification", label: "Certificación" },
          { value: "seminar", label: "Seminario" },
          { value: "other", label: "Otro" },
        ]}
        onChange={(event) => setForm((current) => ({
          ...current,
          educationType: event.target.value as AcademicGradePayload["educationType"],
          academicLevel: event.target.value === "formal_degree" ? current.academicLevel : null,
        }))}
      />
      {form.educationType === "formal_degree" ? (
        <SelectField
          label="Nivel académico"
          required
          placeholder="Seleccionar nivel"
          value={form.academicLevel ?? ""}
          options={[
            { value: "secondary", label: "Bachillerato" },
            { value: "technical_middle", label: "Técnico medio" },
            { value: "technical_higher", label: "Técnico superior" },
            { value: "bachelor", label: "Licenciatura o equivalente" },
            { value: "master", label: "Maestría" },
            { value: "doctorate", label: "Doctorado" },
          ]}
          onChange={(event) => setForm((current) => ({
            ...current,
            academicLevel: event.target.value as AcademicGradePayload["academicLevel"],
          }))}
        />
      ) : null}
      <InputField label="Fecha de graduación" type="date" required max={maximumDate} value={form.graduationDate} onChange={(event) => setForm((current) => ({ ...current, graduationDate: event.target.value }))} />
      <div className="flex justify-end gap-3 border-t border-gray-100 pt-4">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
        <Button type="submit" loading={saving}>Guardar formación</Button>
      </div>
    </form>
  );
}

function LanguageSkillForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: LanguageSkill | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: LanguageSkillPayload) => Promise<void>;
}) {
  const [form, setForm] = useState<LanguageSkillPayload>({
    languageName: initialValue?.languageName ?? "",
    readingLevel: initialValue?.readingLevel ?? "BÁSICO",
    writingLevel: initialValue?.writingLevel ?? "BÁSICO",
    speakingLevel: initialValue?.speakingLevel ?? "BÁSICO",
  });

  return (
    <form
      className="space-y-4"
      onSubmit={(event) => {
        event.preventDefault();
        void onSave(form);
      }}
    >
      <InputField label="Idioma" required maxLength={80} value={form.languageName} onChange={(event) => setForm((current) => ({ ...current, languageName: event.target.value }))} />
      <LanguageLevelSelect label="Nivel de lectura" value={form.readingLevel} onChange={(readingLevel) => setForm((current) => ({ ...current, readingLevel }))} />
      <LanguageLevelSelect label="Nivel de escritura" value={form.writingLevel} onChange={(writingLevel) => setForm((current) => ({ ...current, writingLevel }))} />
      <LanguageLevelSelect label="Nivel oral" value={form.speakingLevel} onChange={(speakingLevel) => setForm((current) => ({ ...current, speakingLevel }))} />
      <div className="flex justify-end gap-3 border-t border-gray-100 pt-4">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
        <Button type="submit" loading={saving}>Guardar idioma</Button>
      </div>
    </form>
  );
}

function LanguageLevelSelect({
  label,
  value,
  onChange,
}: {
  label: string;
  value: string;
  onChange: (value: string) => void;
}) {
  return (
    <label className="flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span>
      <select
        required
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 focus:border-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/20"
      >
        <option value="BÁSICO">Básico</option>
        <option value="INTERMEDIO">Intermedio</option>
        <option value="AVANZADO">Avanzado</option>
        <option value="NATIVO">Nativo</option>
      </select>
    </label>
  );
}

function CurrentJobForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: CurrentJob | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: CurrentJobPayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<CurrentJobPayload>({
    employerName: initialValue?.employerName ?? "",
    positionTitle: initialValue?.positionTitle ?? "",
    officeTelephone: initialValue?.officeTelephone ?? "",
    officeAddress: initialValue?.officeAddress ?? "",
    incorporationDate: initialValue?.incorporationDate ?? maximumDate,
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Empleador" required maxLength={200} value={form.employerName} onChange={(event) => setForm((current) => ({ ...current, employerName: event.target.value }))} />
      <TextareaField label="Cargo" required maxLength={150} value={form.positionTitle} onChange={(event) => setForm((current) => ({ ...current, positionTitle: event.target.value }))} />
      <InputField label="Teléfono de oficina" maxLength={30} value={form.officeTelephone} onChange={(event) => setForm((current) => ({ ...current, officeTelephone: event.target.value }))} />
      <TextareaField label="Dirección de oficina" maxLength={255} value={form.officeAddress} onChange={(event) => setForm((current) => ({ ...current, officeAddress: event.target.value }))} />
      <InputField label="Fecha de incorporación" type="date" required max={maximumDate} value={form.incorporationDate} onChange={(event) => setForm((current) => ({ ...current, incorporationDate: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar trabajo" />
    </form>
  );
}

function ProfessionalExperienceForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: ProfessionalExperience | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: ProfessionalExperiencePayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<ProfessionalExperiencePayload>({
    professionalStartDate: initialValue?.professionalStartDate ?? "",
    workPlace: initialValue?.workPlace ?? "",
    positionTitle: initialValue?.positionTitle ?? "",
    startDate: initialValue?.startDate ?? maximumDate,
    endDate: initialValue?.endDate ?? "",
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Lugar de trabajo" required maxLength={200} value={form.workPlace} onChange={(event) => setForm((current) => ({ ...current, workPlace: event.target.value }))} />
      <TextareaField label="Cargo" required maxLength={150} value={form.positionTitle} onChange={(event) => setForm((current) => ({ ...current, positionTitle: event.target.value }))} />
      <InputField label="Inicio de vida profesional (opcional)" type="date" max={maximumDate} value={form.professionalStartDate} onChange={(event) => setForm((current) => ({ ...current, professionalStartDate: event.target.value }))} />
      <div className="grid gap-4 sm:grid-cols-2">
        <InputField label="Fecha de inicio" type="date" required max={maximumDate} value={form.startDate} onChange={(event) => setForm((current) => ({ ...current, startDate: event.target.value, endDate: current.endDate && current.endDate < event.target.value ? "" : current.endDate }))} />
        <InputField label="Fecha de finalización" type="date" min={form.startDate} max={maximumDate} value={form.endDate} onChange={(event) => setForm((current) => ({ ...current, endDate: event.target.value }))} />
      </div>
      <p className="text-xs text-gray-400">Deja la fecha de finalización vacía si el trabajo continúa vigente.</p>
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar experiencia" />
    </form>
  );
}

function TeachingExperienceForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: TeachingExperience | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: TeachingExperiencePayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<TeachingExperiencePayload>({
    teachingStartDate: initialValue?.teachingStartDate ?? "",
    ucbTeachingStartDate: initialValue?.ucbTeachingStartDate ?? "",
    subject: initialValue?.subject ?? "",
    university: initialValue?.university ?? "",
    startDate: initialValue?.startDate ?? maximumDate,
    endDate: initialValue?.endDate ?? "",
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Materia" required maxLength={200} value={form.subject} onChange={(event) => setForm((current) => ({ ...current, subject: event.target.value }))} />
      <TextareaField label="Universidad" required maxLength={200} value={form.university} onChange={(event) => setForm((current) => ({ ...current, university: event.target.value }))} />
      <div className="grid gap-4 sm:grid-cols-2">
        <InputField label="Inicio en docencia (opcional)" type="date" max={maximumDate} value={form.teachingStartDate} onChange={(event) => setForm((current) => ({ ...current, teachingStartDate: event.target.value }))} />
        <InputField label="Inicio en docencia UCB (opcional)" type="date" max={maximumDate} value={form.ucbTeachingStartDate} onChange={(event) => setForm((current) => ({ ...current, ucbTeachingStartDate: event.target.value }))} />
        <InputField label="Fecha de inicio" type="date" required max={maximumDate} value={form.startDate} onChange={(event) => setForm((current) => ({ ...current, startDate: event.target.value, endDate: current.endDate && current.endDate < event.target.value ? "" : current.endDate }))} />
        <InputField label="Fecha de finalización" type="date" min={form.startDate} max={maximumDate} value={form.endDate} onChange={(event) => setForm((current) => ({ ...current, endDate: event.target.value }))} />
      </div>
      <p className="text-xs text-gray-400">Deja la fecha de finalización vacía si la actividad continúa vigente.</p>
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar experiencia" />
    </form>
  );
}

function CourseTaughtForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: CourseTaught | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: CourseTaughtPayload) => Promise<void>;
}) {
  const [form, setForm] = useState<CourseTaughtPayload>({
    title: initialValue?.title ?? "",
    institution: initialValue?.institution ?? "",
    city: initialValue?.city ?? "",
    country: initialValue?.country ?? "",
  });
  const [placeCountry, setPlaceCountry] = useState(
    formatPlaceCountry(initialValue?.city, initialValue?.country),
  );

  return (
    <form className="space-y-4" onSubmit={(event) => {
      event.preventDefault();
      const location = parsePlaceCountry(placeCountry);
      void onSave({ ...form, ...location });
    }}>
      <TextareaField label="Nombre del curso" required maxLength={200} value={form.title} onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))} />
      <TextareaField label="Institución" required maxLength={200} value={form.institution} onChange={(event) => setForm((current) => ({ ...current, institution: event.target.value }))} />
      <TextareaField label="Lugar/País" maxLength={205} value={placeCountry} placeholder="Ej. Roma / Italia" onChange={(event) => setPlaceCountry(event.target.value)} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar curso" />
    </form>
  );
}

function PublicationForm({
  initialValue,
  publicationTypes,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: Publication | null;
  publicationTypes: CatalogOption[];
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: PublicationPayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<PublicationPayload>({
    publicationTypeId: initialValue?.publicationTypeId ?? publicationTypes[0]?.id ?? "",
    title: initialValue?.title ?? "",
    publicationPlace: initialValue?.publicationPlace ?? "",
    publicationDate: initialValue?.publicationDate ?? maximumDate,
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <CatalogSelect label="Tipo de publicación" value={form.publicationTypeId} options={publicationTypes} onChange={(publicationTypeId) => setForm((current) => ({ ...current, publicationTypeId }))} />
      <TextareaField label="Título" required maxLength={300} value={form.title} onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))} />
      <TextareaField label="Lugar de publicación" maxLength={200} value={form.publicationPlace} onChange={(event) => setForm((current) => ({ ...current, publicationPlace: event.target.value }))} />
      <InputField label="Fecha de publicación" type="date" required max={maximumDate} value={form.publicationDate} onChange={(event) => setForm((current) => ({ ...current, publicationDate: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar publicación" />
    </form>
  );
}

function DistinctionForm({
  initialValue,
  distinctionClasses,
  distinctionTypes,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: Distinction | null;
  distinctionClasses: CatalogOption[];
  distinctionTypes: CatalogOption[];
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: DistinctionPayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<DistinctionPayload>({
    distinctionClassId: initialValue?.distinctionClassId ?? distinctionClasses[0]?.id ?? "",
    distinctionTypeId: initialValue?.distinctionTypeId ?? distinctionTypes[0]?.id ?? "",
    organization: initialValue?.organization ?? "",
    place: initialValue?.place ?? "",
    distinctionDate: initialValue?.distinctionDate ?? maximumDate,
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <div className="grid gap-4 sm:grid-cols-2">
        <CatalogSelect label="Clase de distinción" value={form.distinctionClassId} options={distinctionClasses} onChange={(distinctionClassId) => setForm((current) => ({ ...current, distinctionClassId }))} />
        <CatalogSelect label="Tipo de distinción" value={form.distinctionTypeId} options={distinctionTypes} onChange={(distinctionTypeId) => setForm((current) => ({ ...current, distinctionTypeId }))} />
      </div>
      <TextareaField label="Organización otorgante" required maxLength={200} value={form.organization} onChange={(event) => setForm((current) => ({ ...current, organization: event.target.value }))} />
      <TextareaField label="Lugar" maxLength={200} value={form.place} onChange={(event) => setForm((current) => ({ ...current, place: event.target.value }))} />
      <InputField label="Fecha de distinción" type="date" required max={maximumDate} value={form.distinctionDate} onChange={(event) => setForm((current) => ({ ...current, distinctionDate: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar distinción" />
    </form>
  );
}

function AffiliationForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: Affiliation | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: AffiliationPayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<AffiliationPayload>({
    institution: initialValue?.institution ?? "",
    condition: initialValue?.condition ?? "",
    date: initialValue?.date ?? maximumDate,
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Institución" required maxLength={200} value={form.institution} onChange={(event) => setForm((current) => ({ ...current, institution: event.target.value }))} />
      <TextareaField label="Condición o membresía" required maxLength={100} value={form.condition} onChange={(event) => setForm((current) => ({ ...current, condition: event.target.value }))} />
      <InputField label="Fecha de afiliación" type="date" required max={maximumDate} value={form.date} onChange={(event) => setForm((current) => ({ ...current, date: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar afiliación" />
    </form>
  );
}

function WorkReferenceForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: WorkReference | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: WorkReferencePayload) => Promise<void>;
}) {
  const [form, setForm] = useState<WorkReferencePayload>({
    fullName: initialValue?.fullName ?? "",
    positionTitle: initialValue?.positionTitle ?? "",
    institution: initialValue?.institution ?? "",
    employmentRelationship: initialValue?.employmentRelationship ?? "",
    phone: initialValue?.phone ?? "",
    email: initialValue?.email ?? "",
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Nombre completo" required maxLength={200} value={form.fullName} onChange={(event) => setForm((current) => ({ ...current, fullName: event.target.value }))} />
      <TextareaField label="Cargo" maxLength={150} value={form.positionTitle} onChange={(event) => setForm((current) => ({ ...current, positionTitle: event.target.value }))} />
      <TextareaField label="Institución" maxLength={200} value={form.institution} onChange={(event) => setForm((current) => ({ ...current, institution: event.target.value }))} />
      <TextareaField label="Relación laboral" maxLength={100} value={form.employmentRelationship} onChange={(event) => setForm((current) => ({ ...current, employmentRelationship: event.target.value }))} />
      <div className="grid gap-4 sm:grid-cols-2">
        <InputField label="Teléfono" type="tel" maxLength={30} value={form.phone} onChange={(event) => setForm((current) => ({ ...current, phone: event.target.value }))} />
        <InputField label="Correo" type="email" maxLength={254} value={form.email} onChange={(event) => setForm((current) => ({ ...current, email: event.target.value }))} />
      </div>
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar referencia" />
    </form>
  );
}

function RelativeDeclarationForm({
  initialValue,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: RelativeDeclaration | null;
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: RelativeDeclarationPayload) => Promise<void>;
}) {
  const [form, setForm] = useState<RelativeDeclarationPayload>({
    fullName: initialValue?.fullName ?? "",
    positionTitle: initialValue?.positionTitle ?? "",
    entryYear: initialValue?.entryYear ? String(initialValue.entryYear) : "",
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <TextareaField label="Nombre completo" required maxLength={200} value={form.fullName} onChange={(event) => setForm((current) => ({ ...current, fullName: event.target.value }))} />
      <TextareaField label="Cargo" maxLength={150} value={form.positionTitle} onChange={(event) => setForm((current) => ({ ...current, positionTitle: event.target.value }))} />
      <InputField label="Año de ingreso" type="number" min={1900} max={2200} value={form.entryYear} onChange={(event) => setForm((current) => ({ ...current, entryYear: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar declaración" />
    </form>
  );
}

function AuditActivityForm({
  initialValue,
  auditTypes,
  saving,
  onCancel,
  onSave,
}: {
  initialValue: AuditActivity | null;
  auditTypes: CatalogOption[];
  saving: boolean;
  onCancel: () => void;
  onSave: (payload: AuditActivityPayload) => Promise<void>;
}) {
  const [maximumDate] = useState(() => getPresentDateLimit());
  const [form, setForm] = useState<AuditActivityPayload>({
    auditTypeId: initialValue?.auditTypeId ?? auditTypes[0]?.id ?? "",
    title: initialValue?.title ?? "",
    contractingOrganization: initialValue?.contractingOrganization ?? "",
    activityDate: initialValue?.activityDate ?? maximumDate,
  });

  return (
    <form className="space-y-4" onSubmit={(event) => { event.preventDefault(); void onSave(form); }}>
      <CatalogSelect label="Tipo de auditoría o consultoría" value={form.auditTypeId} options={auditTypes} onChange={(auditTypeId) => setForm((current) => ({ ...current, auditTypeId }))} />
      <TextareaField label="Título de la actividad" required maxLength={300} value={form.title} onChange={(event) => setForm((current) => ({ ...current, title: event.target.value }))} />
      <TextareaField label="Organización contratante" required maxLength={200} value={form.contractingOrganization} onChange={(event) => setForm((current) => ({ ...current, contractingOrganization: event.target.value }))} />
      <InputField label="Fecha de la actividad" type="date" required max={maximumDate} value={form.activityDate} onChange={(event) => setForm((current) => ({ ...current, activityDate: event.target.value }))} />
      <FormActions saving={saving} onCancel={onCancel} submitLabel="Guardar actividad" />
    </form>
  );
}

function CatalogSelect({
  label,
  value,
  options,
  onChange,
}: {
  label: string;
  value: string;
  options: CatalogOption[];
  onChange: (value: string) => void;
}) {
  return (
    <label className="flex flex-col gap-1">
      <span className="text-xs font-semibold uppercase tracking-wide text-gray-600">{label}</span>
      <select
        required
        value={value}
        onChange={(event) => onChange(event.target.value)}
        className="rounded-lg border border-gray-200 bg-white px-3 py-2.5 text-sm text-gray-800 focus:border-[var(--ucb-purple)] focus:outline-none focus:ring-2 focus:ring-[var(--ucb-purple)]/20"
      >
        {options.length === 0 ? <option value="">Sin opciones disponibles</option> : null}
        {options.map((option) => <option key={option.id} value={option.id}>{option.title}</option>)}
      </select>
    </label>
  );
}

function FormActions({
  saving,
  onCancel,
  submitLabel,
}: {
  saving: boolean;
  onCancel: () => void;
  submitLabel: string;
}) {
  return (
    <div className="flex justify-end gap-3 border-t border-gray-100 pt-4">
      <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
      <Button type="submit" loading={saving}>{submitLabel}</Button>
    </div>
  );
}

function DocumentsTab({ documents, onUpload }: { documents: CandidateDocument[]; onUpload: () => void }) {
  return (
    <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm">
      <div className="flex items-center justify-between gap-4">
        <div><h2 className="font-bold text-gray-900">Documentos</h2><p className="mt-1 text-sm text-gray-500">Respaldos académicos, profesionales, docentes y de identificación.</p></div>
        <CanWrite><Button onClick={onUpload}>Adjuntar respaldos</Button></CanWrite>
      </div>
      {documents.length === 0 ? <div className="mt-5"><EmptyState title="Sin documentos" description="No hay documentos de respaldo para este candidato." /></div> : (
        <div className="mt-5 divide-y divide-gray-100">
          {documents.map((document) => (
            <div key={document.id} className="flex flex-col justify-between gap-3 py-4 sm:flex-row sm:items-center">
              <div className="flex min-w-0 items-center gap-3">
                <span className="flex h-10 w-10 shrink-0 items-center justify-center rounded-lg bg-gray-50 text-gray-400">▤</span>
                <div className="min-w-0"><p className="truncate font-medium text-gray-800" title={document.name}>{document.name}</p><p className="text-xs text-gray-400">{documentTypeLabel(document.type)} · {new Date(document.uploadDate).toLocaleDateString("es-BO")}{document.fileSize ? ` · ${formatDocumentSize(document.fileSize)}` : ""}</p></div>
              </div>
              <div className="flex items-center gap-3">
                <button type="button" onClick={() => window.open(`/api/candidate-documents/${document.id}/file`, "_blank", "noopener,noreferrer")} className="text-sm font-semibold text-[var(--ucb-purple)] hover:underline">Ver</button>
                <a href={`/api/candidate-documents/${document.id}/file?download=true`} className="text-sm font-semibold text-[var(--ucb-purple)] hover:underline">Descargar</a>
              </div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}

function PostulationsTab({ postulations }: { postulations: Postulation[] }) {
  if (postulations.length === 0) return <EmptyState title="Sin postulaciones" description="Este candidato todavía no está vinculado a una convocatoria." />;
  return <div className="space-y-3">{postulations.map((item) => <article key={item.id} className="rounded-2xl border border-gray-100 bg-white p-5 shadow-sm"><div className="flex flex-col justify-between gap-3 sm:flex-row sm:items-center"><div><h3 className="font-semibold text-gray-900">{item.convocatoryTitle}</h3><p className="mt-1 text-xs text-gray-400">Registrada el {new Date(item.applicationDate).toLocaleDateString("es-BO")}</p></div><span className="rounded-full bg-blue-50 px-3 py-1 text-xs font-semibold text-blue-700">{postulationStatus(item.status)}</span></div></article>)}</div>;
}

function ActivityTab({ candidate }: { candidate: Candidate }) {
  const events = [{ title: "Perfil creado", date: candidate.createdAt, detail: "Registro inicial del candidato." }, ...candidate.documents.map((document) => ({ title: "Documento adjuntado", date: document.uploadDate, detail: document.name }))].sort((a, b) => new Date(b.date).getTime() - new Date(a.date).getTime());
  return <section className="rounded-2xl border border-gray-100 bg-white p-6 shadow-sm"><h2 className="font-bold text-gray-900">Historial de actividad</h2><ol className="mt-6 space-y-5">{events.map((event, index) => <li key={`${event.title}-${event.date}`} className="flex gap-4"><div className="flex flex-col items-center"><span className="h-3 w-3 rounded-full bg-[var(--ucb-purple)]" />{index < events.length - 1 ? <span className="h-full w-px bg-gray-200" /> : null}</div><div className="pb-4"><p className="text-sm font-semibold text-gray-800">{event.title}</p><p className="mt-1 text-sm text-gray-500">{event.detail}</p><p className="mt-1 text-xs text-gray-400">{new Date(event.date).toLocaleString("es-BO")}</p></div></li>)}</ol></section>;
}

const SUPPORT_DOCUMENT_OPTIONS: Array<{ type: CandidateDocument["type"]; label: string; description: string }> = [
  { type: "subject_plan", label: "Plan de asignatura", description: "Propuesta o planificación de la materia." },
  { type: "academic_support", label: "Respaldos de formación académica", description: "Títulos, diplomas y certificados académicos." },
  { type: "professional_support", label: "Respaldos de experiencia profesional", description: "Certificados de trabajo u otros comprobantes." },
  { type: "teaching_support", label: "Respaldos de experiencia docente", description: "Certificados de docencia universitaria." },
  { type: "identity_copy", label: "Copia de identificación", description: "Carnet de identidad o documento equivalente." },
];

function DocumentUpload({ saving, onCancel, onSave }: { saving: boolean; onCancel: () => void; onSave: (items: Array<{ file: File; type: CandidateDocument["type"] }>) => Promise<void> }) {
  const [selected, setSelected] = useState<Partial<Record<CandidateDocument["type"], File[]>>>({});
  const [error, setError] = useState("");
  const checkedTypes = SUPPORT_DOCUMENT_OPTIONS.filter((option) => selected[option.type] !== undefined);
  const readyItems = SUPPORT_DOCUMENT_OPTIONS.flatMap((option) => (selected[option.type] ?? []).map((file) => ({ file, type: option.type })));
  const missingFiles = checkedTypes.some((option) => (selected[option.type] ?? []).length === 0);

  function toggle(type: CandidateDocument["type"], checked: boolean) {
    setSelected((current) => {
      const next = { ...current };
      if (checked) next[type] = [];
      else delete next[type];
      return next;
    });
    setError("");
  }

  function chooseFiles(type: CandidateDocument["type"], files: File[]) {
    if (files.some((file) => file.size === 0 || file.size > 10 * 1024 * 1024)) {
      setError("Cada documento debe contener información y ocupar como máximo 10 MB.");
      return;
    }
    if (files.some((file) => !file.name.toLowerCase().endsWith(".pdf") || (file.type !== "" && file.type !== "application/pdf"))) {
      setError("Los documentos de respaldo deben estar en formato PDF.");
      return;
    }
    const nextSelections = { ...selected, [type]: files };
    const totalSize = Object.values(nextSelections).flat().reduce((total, file) => total + file.size, 0);
    if (totalSize > 60 * 1024 * 1024) {
      setError("La selección completa no puede superar 60 MB.");
      return;
    }
    setSelected((current) => ({ ...current, [type]: files }));
    setError("");
  }

  async function submit() {
    if (missingFiles || readyItems.length === 0) return;
    setError("");
    try {
      await onSave(readyItems);
    } catch (uploadError) {
      setError(uploadError instanceof Error ? uploadError.message : "No fue posible adjuntar los documentos.");
    }
  }

  return (
    <form onSubmit={(event) => { event.preventDefault(); void submit(); }}>
      <div className="space-y-3">
        {SUPPORT_DOCUMENT_OPTIONS.map((option) => {
          const files = selected[option.type];
          const checked = files !== undefined;
          return (
            <div key={option.type} className={`rounded-xl border p-4 ${checked ? "border-purple-200 bg-purple-50/40" : "border-gray-200"}`}>
              <label className="flex cursor-pointer items-start gap-3">
                <input type="checkbox" checked={checked} disabled={saving} onChange={(event) => toggle(option.type, event.target.checked)} className="mt-1 accent-[var(--ucb-purple)]" />
                <span><span className="block text-sm font-semibold text-gray-800">{option.label}</span><span className="mt-1 block text-xs text-gray-500">{option.description}</span></span>
              </label>
              {checked ? (
                <label className="mt-3 flex cursor-pointer items-center justify-between gap-3 rounded-lg border border-dashed border-purple-200 bg-white px-3 py-3 text-sm hover:border-[var(--ucb-purple)]">
                  <span className="min-w-0"><span className="block font-semibold text-[var(--ucb-purple)]">Seleccionar archivo{option.type.endsWith("support") ? "s" : ""}</span><span className="mt-1 block truncate text-xs text-gray-500">{files.length > 0 ? files.map((file) => file.name).join(", ") : "Solo PDF · máximo 10 MB por archivo"}</span></span>
                  <span className="shrink-0 text-lg text-[var(--ucb-purple)]">⇧</span>
                  <input type="file" multiple={option.type.endsWith("support")} accept="application/pdf,.pdf" className="hidden" onChange={(event) => chooseFiles(option.type, Array.from(event.target.files ?? []))} />
                </label>
              ) : null}
            </div>
          );
        })}
      </div>
      {error ? <p role="alert" className="mt-4 rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{error}</p> : null}
      <div className="mt-6 flex justify-end gap-3 border-t border-gray-100 pt-4">
        <Button type="button" variant="ghost" onClick={onCancel} disabled={saving}>Cancelar</Button>
        <Button type="submit" disabled={readyItems.length === 0 || missingFiles} loading={saving}>{readyItems.length > 0 ? `Adjuntar ${readyItems.length} ${readyItems.length === 1 ? "documento" : "documentos"}` : "Adjuntar documentos"}</Button>
      </div>
    </form>
  );
}

function Info({ label, value }: { label: string; value: string }) { return <div><dt className="text-xs font-semibold uppercase tracking-wide text-gray-400">{label}</dt><dd className="mt-1 text-sm text-gray-700">{value || "—"}</dd></div>; }
function academicClassificationLabel(item: AcademicGrade) {
  const levelLabels = {
    secondary: "Bachillerato",
    technical_middle: "Técnico medio",
    technical_higher: "Técnico superior",
    bachelor: "Licenciatura",
    master: "Maestría",
    doctorate: "Doctorado",
  } as const;
  const typeLabels = {
    formal_degree: "Título académico formal",
    diploma: "Diplomado",
    specialization: "Especialización",
    course: "Curso o taller",
    certification: "Certificación",
    seminar: "Seminario",
    other: "Otra formación",
  } as const;
  return item.academicLevel ? levelLabels[item.academicLevel] : typeLabels[item.educationType];
}

function documentTypeLabel(type: CandidateDocument["type"]) {
  if (type === "ucb_resume") return "Hoja de vida UCB";
  return SUPPORT_DOCUMENT_OPTIONS.find((option) => option.type === type)?.label ?? type;
}
function formatDocumentSize(value: number) {
  if (value < 1024) return `${value} B`;
  if (value < 1024 * 1024) return `${(value / 1024).toFixed(1)} KB`;
  return `${(value / 1024 / 1024).toFixed(1)} MB`;
}
function postulationStatus(status: Postulation["status"]) { return { pending: "Recepción", in_review: "En revisión", approved: "Aprobada", rejected: "Rechazada" }[status]; }
function normalize(value: string) { return value.normalize("NFD").replace(/[\u0300-\u036f]/g, "").replace(/[^a-zA-Z0-9]/g, "").toLowerCase(); }
