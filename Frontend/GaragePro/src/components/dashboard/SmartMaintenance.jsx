import { useState, useEffect } from 'react';
import { FaWrench, FaExclamationTriangle, FaCheckCircle, FaClock, FaCalculator, FaHistory, FaCalendarPlus } from 'react-icons/fa';
import { api } from '../../utils/api';
import { useAuth } from '../../context/AuthContext';

const PRIORITY_STYLES = {
  HIGH_PRIORITY: 'bg-red-500/20 text-red-400 border-red-500/40',
  DUE: 'bg-amber-500/20 text-amber-400 border-amber-500/40',
  UPCOMING: 'bg-sky-500/20 text-sky-400 border-sky-500/40',
  NORMAL: 'bg-emerald-500/20 text-emerald-400 border-emerald-500/40',
};

const SmartMaintenance = () => {
  const { setIsBookingOpen } = useAuth();
  const [vehicles, setVehicles] = useState([]);
  const [selectedVehicleId, setSelectedVehicleId] = useState('');
  const [currentMileage, setCurrentMileage] = useState('');
  const [previousServiceMileage, setPreviousServiceMileage] = useState('');
  const [reportedIssues, setReportedIssues] = useState('');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    api.get('/vehicles')
      .then((data) => {
        const list = Array.isArray(data) ? data : [];
        setVehicles(list);
        if (list.length > 0) {
          setSelectedVehicleId(String(list[0].vehicleId));
          setCurrentMileage(String(list[0].currentMileage ?? 0));
        }
      })
      .catch((err) => setError(err.message || 'Failed to load vehicles'));
  }, []);

  const handleVehicleChange = (id) => {
    setSelectedVehicleId(id);
    const v = vehicles.find((item) => String(item.vehicleId) === String(id));
    if (v && v.currentMileage != null) {
      setCurrentMileage(String(v.currentMileage));
    }
  };

  const handleAnalyze = async (e) => {
    e.preventDefault();
    if (!selectedVehicleId) {
      setError('Please add and select a vehicle first.');
      return;
    }
    setLoading(true);
    setError('');
    try {
      const payload = {
        vehicleId: Number(selectedVehicleId),
        currentMileage: currentMileage !== '' ? Number(currentMileage) : 0,
        previousServiceMileage: previousServiceMileage !== '' ? Number(previousServiceMileage) : 0,
        reportedIssues: reportedIssues.trim() || null,
      };
      const data = await api.post('/maintenance/recommendations', payload);
      setResult(data);
    } catch (err) {
      setError(err.message || 'Failed to generate maintenance recommendations');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-white flex items-center gap-2">
            <FaWrench className="text-accent" /> Smart Vehicle Maintenance & Cost Estimator
          </h1>
          <p className="text-slate-400 text-sm mt-1">
            Rule-based maintenance interval analysis using your vehicle mileage, service history, and configurable rate cards.
          </p>
        </div>
      </div>

      <form onSubmit={handleAnalyze} className="bg-slate-900 border border-surface-border rounded-xl p-5 grid grid-cols-1 md:grid-cols-4 gap-4">
        <div>
          <label className="block text-xs text-slate-400 mb-1">Select Vehicle</label>
          <select
            value={selectedVehicleId}
            onChange={(e) => handleVehicleChange(e.target.value)}
            className="w-full bg-slate-950 border border-surface-border rounded-lg px-3 py-2 text-white text-sm"
          >
            {vehicles.length === 0 && <option value="">No vehicles registered</option>}
            {vehicles.map((v) => (
              <option key={v.vehicleId} value={v.vehicleId}>
                {v.registrationNumber} — {v.make} {v.model} ({v.year})
              </option>
            ))}
          </select>
        </div>
        <div>
          <label className="block text-xs text-slate-400 mb-1">Current Mileage (km)</label>
          <input
            type="number"
            min="0"
            value={currentMileage}
            onChange={(e) => setCurrentMileage(e.target.value)}
            placeholder="e.g. 16500"
            className="w-full bg-slate-950 border border-surface-border rounded-lg px-3 py-2 text-white text-sm"
          />
        </div>
        <div>
          <label className="block text-xs text-slate-400 mb-1">Last Service Mileage (km)</label>
          <input
            type="number"
            min="0"
            value={previousServiceMileage}
            onChange={(e) => setPreviousServiceMileage(e.target.value)}
            placeholder="e.g. 10000"
            className="w-full bg-slate-950 border border-surface-border rounded-lg px-3 py-2 text-white text-sm"
          />
        </div>
        <div>
          <label className="block text-xs text-slate-400 mb-1">Reported Issues (optional)</label>
          <input
            type="text"
            value={reportedIssues}
            onChange={(e) => setReportedIssues(e.target.value)}
            placeholder="e.g. brake squeak, battery weak"
            className="w-full bg-slate-950 border border-surface-border rounded-lg px-3 py-2 text-white text-sm"
          />
        </div>
        <div className="md:col-span-4 flex justify-end">
          <button
            type="submit"
            disabled={loading || vehicles.length === 0}
            className="px-5 py-2.5 bg-accent hover:bg-accent/90 disabled:opacity-50 text-slate-950 font-semibold rounded-lg text-sm transition"
          >
            {loading ? 'Analyzing...' : 'Generate Recommendations & Estimate'}
          </button>
        </div>
      </form>

      {error && (
        <div className="bg-red-500/10 border border-red-500/30 text-red-400 px-4 py-3 rounded-lg text-sm">
          {error}
        </div>
      )}

      {result && (
        <div className="space-y-6">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-4">
            <div className="bg-slate-900 border border-surface-border rounded-xl p-4">
              <div className="text-xs text-slate-400">Vehicle</div>
              <div className="text-lg font-bold text-white mt-1">{result.registrationNumber}</div>
              <div className="text-xs text-slate-400 mt-1">
                {result.vehicleModel} • {result.vehicleType} • {result.currentMileage} km
              </div>
            </div>
            <div className="bg-slate-900 border border-surface-border rounded-xl p-4">
              <div className="text-xs text-slate-400 flex items-center gap-1">
                <FaCalculator /> Estimated Total Cost ({result.costType})
              </div>
              <div className="text-2xl font-bold text-accent mt-1">
                ₹{Number(result.grandTotalEstimatedCost || 0).toFixed(2)}
              </div>
              <div className="text-xs text-slate-400 mt-1">
                Service: ₹{Number(result.totalEstimatedServiceCharges || 0).toFixed(2)} | Parts: ₹{Number(result.totalEstimatedPartsCost || 0).toFixed(2)} | Labor: ₹{Number(result.totalEstimatedLaborCharges || 0).toFixed(2)} | Tax: ₹{Number(result.totalEstimatedTax || 0).toFixed(2)}
              </div>
            </div>
            <div className="bg-slate-900 border border-surface-border rounded-xl p-4 flex flex-col justify-between">
              <div className="text-xs text-slate-400">{result.costDisclaimer}</div>
              <button
                onClick={() => setIsBookingOpen(true)}
                className="mt-3 w-full py-2 px-4 bg-accent hover:bg-accent/90 text-slate-950 font-semibold rounded-lg text-sm flex items-center justify-center gap-2"
              >
                <FaCalendarPlus /> Book Recommended Service
              </button>
            </div>
          </div>

          <div className="bg-slate-900 border border-surface-border rounded-xl p-5 space-y-3">
            <h2 className="text-lg font-semibold text-white">Maintenance Recommendations & Reminders</h2>
            <div className="space-y-3">
              {(result.recommendations || []).map((rec, idx) => (
                <div key={idx} className="bg-slate-950 border border-surface-border rounded-lg p-4 flex flex-col md:flex-row md:items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      {rec.priority === 'HIGH_PRIORITY' ? <FaExclamationTriangle className="text-red-400" /> :
                        rec.priority === 'NORMAL' ? <FaCheckCircle className="text-emerald-400" /> :
                        <FaClock className="text-amber-400" />}
                      <span className="font-semibold text-white">{rec.taskName}</span>
                      <span className={`text-xs px-2 py-0.5 rounded-full border ${PRIORITY_STYLES[rec.priority] || PRIORITY_STYLES.NORMAL}`}>
                        {rec.priority}
                      </span>
                    </div>
                    <p className="text-xs text-slate-400 mt-1">{rec.reason}</p>
                    <p className="text-xs text-slate-500 mt-0.5">
                      Configured interval: {rec.configuredIntervalKm} km / {rec.configuredIntervalDays} days • Service Type: {rec.bookableServiceType}
                    </p>
                  </div>
                  <div className="text-right shrink-0">
                    <div className="text-sm font-bold text-white">Est. ₹{Number(rec.totalEstimatedCost || 0).toFixed(2)}</div>
                    <div className="text-xs text-slate-500">
                      Parts ₹{Number(rec.estimatedPartsCost).toFixed(0)} + Labor ₹{Number(rec.laborCharges).toFixed(0)} + Svc ₹{Number(rec.serviceCharge).toFixed(0)} + Tax ₹{Number(rec.taxAmount).toFixed(0)}
                    </div>
                  </div>
                </div>
              ))}
            </div>
          </div>

          <div className="bg-slate-900 border border-surface-border rounded-xl p-5">
            <h2 className="text-lg font-semibold text-white flex items-center gap-2 mb-3">
              <FaHistory className="text-accent" /> Previous Maintenance History ({(result.previousMaintenanceHistory || []).length})
            </h2>
            {(result.previousMaintenanceHistory || []).length === 0 ? (
              <p className="text-sm text-slate-400">No prior service records found for this vehicle.</p>
            ) : (
              <div className="space-y-2">
                {result.previousMaintenanceHistory.map((h) => (
                  <div key={h.recordId} className="bg-slate-950 border border-surface-border rounded-lg px-4 py-2.5 flex items-center justify-between text-sm">
                    <div>
                      <span className="text-white font-medium">{h.serviceType}</span>
                      {h.remarks && <span className="text-slate-400 ml-2">— {h.remarks}</span>}
                    </div>
                    <span className="text-xs px-2 py-0.5 rounded bg-slate-800 text-slate-300">{h.status}</span>
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
};

export default SmartMaintenance;
