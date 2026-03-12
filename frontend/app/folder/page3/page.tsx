import Link from "next/link";

export default function Page3() {
  return (
    <main className="min-h-screen p-8">
      <h1 className="text-3xl font-bold">Page 3</h1>
      <nav className="mt-6 flex gap-3">
        <Link className="rounded border px-4 py-2" href="/">
          Back to Page 1
        </Link>
        <Link className="rounded border px-4 py-2" href="/folder/page2">
          Go to Page 2
        </Link>
      </nav>
    </main>
  );
}
