import { UtilityApartmentDto } from '../../api/utilities';

interface TenantApartmentsCardProps {
  apartments: UtilityApartmentDto[];
}

export default function TenantApartmentsCard({ apartments }: TenantApartmentsCardProps) {
  if (apartments.length === 0) {
    return (
      <section className="rounded-2xl bg-white p-6 shadow-md">
        <h2 className="text-lg font-semibold text-slate-900">My Apartment</h2>
        <p className="mt-2 text-sm text-amber-700">
          No apartment is currently assigned to your account. Contact your building administrator to link your
          apartment.
        </p>
      </section>
    );
  }

  return (
    <section className="rounded-2xl bg-white p-6 shadow-md">
      <div className="mb-4 border-b border-slate-200 pb-3">
        <h2 className="text-lg font-semibold text-slate-900">
          {apartments.length === 1 ? 'My Apartment' : `My Apartments (${apartments.length})`}
        </h2>
        <p className="text-sm text-slate-600">
          Apartment details used to calculate your monthly maintenance bills.
        </p>
      </div>

      <div className={`grid gap-4 ${apartments.length > 1 ? 'sm:grid-cols-2' : ''}`}>
        {apartments.map((apt) => (
          <div
            key={apt.id}
            className="flex flex-wrap items-center justify-between gap-4 rounded-xl border border-slate-200 bg-slate-50/60 p-4"
          >
            <div>
              <p className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                {apt.entranceName}
              </p>
              <p className="mt-0.5 text-lg font-bold text-slate-900">
                Apartment {apt.apartmentNumber}
              </p>
            </div>

            <dl className="flex flex-wrap gap-6">
              <div>
                <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  Usable Area
                </dt>
                <dd className="mt-0.5 font-mono text-base font-semibold text-slate-900">
                  {apt.usableArea.toFixed(2)} m²
                </dd>
              </div>
              <div>
                <dt className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  Occupants
                </dt>
                <dd className="mt-0.5 font-mono text-base font-semibold text-slate-900">
                  {apt.personsCount}
                </dd>
              </div>
            </dl>
          </div>
        ))}
      </div>
    </section>
  );
}
