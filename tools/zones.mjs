// Public-domain tzdb place names from https://github.com/eggert/tz/tree/8ddc342da873577625dd56cc5769dc168fc03907.
// zone.tab intentionally keeps one row per territory, even if rules coincide since 1970.
// No offsets are bundled. The event's zone rules always come from the user's device.
// Run from the Android project with node tools/zones.mjs TZDB_DIR WEB_ORBITAL_DIR
import { readFileSync, writeFileSync } from "node:fs";
import { join } from "node:path";

const [, , input, web] = process.argv;
if (!input || !web) throw Error("Supply the tzdb and web Orbital directories");
const read = (file) => readFileSync(join(input, file), "utf8");
function rows(file) {
  return read(file)
    .split(/\r?\n/)
    .filter((s) => s && !s.startsWith("#"))
    .map((s) => s.split("\t"));
}
const countries = Object.fromEntries(rows("iso3166.tab"));
Object.assign(countries, {
  GB: "United Kingdom",
  KR: "South Korea",
  KP: "North Korea",
  AS: "American Samoa",
  WS: "Samoa",
  VI: "US Virgin Islands",
  VG: "British Virgin Islands",
});
const places = rows("zone.tab");
const byId = new Set(places.map((r) => r[2]));
const links = new Map();
for (const line of read("backward").split(/\r?\n/)) {
  if (!line.startsWith("Link")) continue;
  const [, to, from] = line.split(/\s+/);
  if (byId.has(from)) continue;
  const target = line.match(/#=\s+(\S+)/)?.[1] || to;
  if (!links.has(target)) links.set(target, []);
  links.get(target).push(from);
}
const location = {
  Costa_Rica: "San José",
  Puerto_Rico: "San Juan",
  Jamaica: "Kingston",
  Panama: "Panama City",
  Guatemala: "Guatemala City",
  El_Salvador: "San Salvador",
  Barbados: "Bridgetown",
  Aruba: "Oranjestad",
  Maldives: "Malé",
  Cayman: "George Town",
  Guyana: "Georgetown",
  Fiji: "Suva",
  Guam: "Hagåtña",
  Azores: "Ponta Delgada",
  Madeira: "Funchal",
  Tahiti: "Papeete",
  Mauritius: "Port Louis",
  Malta: "Valletta",
  Qatar: "Doha",
  Sao_Paulo: "São Paulo",
  Bogota: "Bogotá",
  St_Johns: "St. John’s",
  Reunion: "Saint-Denis",
  Zurich: "Zürich",
  Ho_Chi_Minh: "Ho Chi Minh City",
  Auckland: "Auckland",
  Lord_Howe: "Lord Howe Island",
  Chatham: "Chatham Islands",
  Faroe: "Tórshavn",
  Canary: "Las Palmas",
  Isle_of_Man: "Douglas",
};
const states = {};
function state(region, cities) {
  for (const city of cities.split(" ")) states[city] = region;
}
state("NY", "New_York");
state("California", "Los_Angeles");
state("Illinois", "Chicago");
state("Michigan", "Detroit Menominee");
state("Idaho", "Boise");
state("Colorado", "Denver");
state("Arizona", "Phoenix");
state("Hawaii", "Honolulu");
state("Kentucky", "Louisville Monticello");
state(
  "Indiana",
  "Indianapolis Vincennes Winamac Marengo Petersburg Vevay Knox Tell_City",
);
state("North Dakota", "Center New_Salem Beulah");
state("Alaska", "Anchorage Juneau Sitka Metlakatla Yakutat Nome Adak");
state("Ontario", "Toronto Atikokan");
state("Alberta", "Edmonton");
state("British Columbia", "Vancouver Creston Dawson_Creek Fort_Nelson");
state("Saskatchewan", "Regina Swift_Current");
state("Manitoba", "Winnipeg");
state("New Brunswick", "Moncton");
state("Nova Scotia", "Halifax Glace_Bay");
state("Newfoundland and Labrador", "St_Johns Goose_Bay");
state("Yukon", "Whitehorse Dawson");
state("Northwest Territories", "Inuvik");
state("Nunavut", "Iqaluit Cambridge_Bay Rankin_Inlet Resolute");
state("New South Wales", "Sydney Broken_Hill Lord_Howe");
state("Queensland", "Brisbane Lindeman");
state("Victoria", "Melbourne");
state("Northern Territory", "Darwin");
state("Tasmania", "Hobart Macquarie");
state("Western Australia", "Perth Eucla");
state("South Australia", "Adelaide");
state("West Bengal", "Kolkata");
state("Quebec", "Blanc-Sablon");
const regions = {};
function group(title, terms, cities) {
  for (const name of cities.split(" ")) regions[name] = [title, terms];
}
group(
  "Pacific Time",
  "PT PST PDT Pacific Standard Time Pacific Daylight Time",
  "Los_Angeles Vancouver",
);
group(
  "Eastern Time",
  "ET EST EDT Eastern Standard Time Eastern Daylight Time",
  "New_York Detroit Louisville Monticello Indianapolis Vincennes Winamac Marengo Petersburg Vevay Toronto Iqaluit",
);
group(
  "Central Time",
  "CT CST CDT Central Standard Time Central Daylight Time",
  "Chicago Knox Tell_City Menominee Center New_Salem Beulah Winnipeg Rankin_Inlet Resolute",
);
group("Central Standard Time", "CST", "Regina Swift_Current");
group(
  "Mountain Time",
  "MT MST MDT Mountain Standard Time Mountain Daylight Time",
  "Denver Boise Edmonton Cambridge_Bay Inuvik",
);
group("Mountain Standard Time", "MST Arizona", "Phoenix");
group(
  "Alaska Time",
  "AKST AKDT",
  "Anchorage Sitka Juneau Nome Metlakatla Yakutat",
);
group("Hawaii Time", "HST Hawaii Aleutian", "Honolulu");
group("Hawaii–Aleutian Time", "HST HDT", "Adak");
group(
  "Atlantic Time",
  "AST ADT",
  "Halifax Glace_Bay Moncton Goose_Bay Bermuda",
);
group("Newfoundland Time", "NST NDT", "St_Johns");
group(
  "Central European Time",
  "CET CEST Central European Summer Time European Central Time",
  "Amsterdam Andorra Belgrade Berlin Bratislava Brussels Budapest Busingen Copenhagen Gibraltar Ljubljana Luxembourg Madrid Malta Monaco Oslo Paris Podgorica Prague Rome San_Marino Sarajevo Skopje Stockholm Tirane Vaduz Vatican Vienna Warsaw Zagreb Zurich",
);
group(
  "Eastern European Time",
  "EET EEST",
  "Athens Bucharest Helsinki Kyiv Nicosia Riga Sofia Tallinn Vilnius Famagusta Chisinau",
);
group("Western European Time", "WET WEST", "Lisbon Madeira Canary");
group(
  "UK time",
  "GMT BST British Summer Time Greenwich Mean Time",
  "London Jersey Guernsey Isle_of_Man",
);
group("Irish time", "IST GMT Irish Standard Time", "Dublin");
group("India Standard Time", "IST Indian Standard Time", "Kolkata");
group("Nepal Time", "NPT", "Kathmandu");
group("Pakistan Standard Time", "PKT", "Karachi");
group("Japan Standard Time", "JST", "Tokyo");
group("Korea Standard Time", "KST", "Seoul");
group("China Standard Time", "CST Beijing Time", "Shanghai");
group("Singapore Time", "SGT", "Singapore");
group("Hong Kong Time", "HKT", "Hong_Kong");
group("Philippine Time", "PHT", "Manila");
group("Israel Time", "IST IDT Israel Standard Time", "Jerusalem");
group(
  "Australian Eastern Time",
  "AEST AEDT Australian Eastern Standard Daylight Time",
  "Sydney Melbourne Hobart Macquarie",
);
group("Australian Eastern Standard Time", "AEST", "Brisbane Lindeman");
group(
  "Australian Central Time",
  "ACST ACDT Australian Central Standard Daylight Time",
  "Adelaide Broken_Hill",
);
group("Australian Central Standard Time", "ACST", "Darwin");
group("Australian Western Standard Time", "AWST", "Perth");
group("New Zealand Time", "NZST NZDT", "Auckland");
group("Chatham Time", "CHAST CHADT", "Chatham");
group("Brasília Time", "BRT Brazil", "Sao_Paulo");
group("Moscow Time", "MSK", "Moscow");
group("Gulf Standard Time", "GST", "Dubai Muscat");
group("South Africa Standard Time", "SAST", "Johannesburg Maseru Mbabane");
group(
  "East Africa Time",
  "EAT",
  "Nairobi Addis_Ababa Kampala Dar_es_Salaam Mogadishu",
);
group("West Africa Time", "WAT", "Lagos Luanda Kinshasa Douala");
const keywords = {
  US: "USA United States of America",
  GB: "UK Britain Great Britain",
  AE: "UAE",
  CZ: "Czechia",
  TR: "Türkiye",
  NZ: "Aotearoa",
  KR: "Republic of Korea",
};
// Secondary cities are search hints. Results always show the actual representative zone.
const near = {
  Los_Angeles:
    "CA LA San Francisco San Diego San Jose Oakland Sacramento Seattle Washington WA Portland Oregon OR Las Vegas Nevada NV",
  Chicago:
    "IL Texas TX Houston Dallas Austin San Antonio Minnesota Minneapolis Wisconsin Milwaukee Nashville Tennessee Kansas City St Louis Missouri Alabama Iowa Des Moines Louisiana New Orleans Oklahoma Nebraska",
  New_York:
    "NY NYC Philadelphia Pennsylvania PA Boston Massachusetts MA Washington DC Baltimore Maryland Miami Orlando Florida FL Atlanta Georgia GA Cleveland Ohio Pittsburgh New Jersey North Carolina South Carolina Maine New England Virginia Charlotte",
  Denver:
    "CO Colorado Springs Utah Salt Lake City Albuquerque New Mexico Montana Wyoming",
  Phoenix: "AZ Tucson",
  Boise: "ID",
  Anchorage: "AK Fairbanks",
  Honolulu: "HI Oahu",
  Detroit: "MI",
  Louisville: "KY",
  Indianapolis: "IN",
  Vancouver: "BC Victoria",
  Toronto: "ON Ottawa Ontario Quebec Montreal QC",
  Halifax: "NS PEI",
  Edmonton: "AB Calgary",
  Sydney: "NSW Canberra ACT Newcastle",
  Melbourne: "VIC",
  Brisbane: "QLD Gold Coast",
  Perth: "WA",
  London:
    "England Wales Scotland Northern Ireland London Manchester Edinburgh Belfast Cardiff Liverpool Glasgow Birmingham",
  Paris: "Lyon Marseille",
  Berlin: "Munich München Hamburg Frankfurt",
  Rome: "Milan Florence Venice",
  Madrid: "Barcelona Valencia",
  Zurich: "Geneva Bern",
  Amsterdam: "Rotterdam",
  Lisbon: "Porto",
  Kolkata:
    "Calcutta Delhi New Delhi Mumbai Bombay Pune Hyderabad Bangalore Bengaluru Chennai Goa Gujarat Kerala",
  Shanghai: "Beijing Guangzhou Shenzhen",
  Tokyo: "Osaka Kyoto",
  Auckland: "Wellington Christchurch",
  Sao_Paulo: "Rio de Janeiro Brasilia",
  Johannesburg: "Cape Town Pretoria Durban",
  Dubai: "Abu Dhabi",
  Karachi: "Islamabad Lahore",
  Manila: "Cebu",
  Bangkok: "Chiang Mai",
  Jerusalem: "Tel Aviv",
  Taipei: "Taichung",
  Ho_Chi_Minh: "Saigon",
  Kathmandu: "Katmandu",
  Kyiv: "Kiev",
  Costa_Rica: "San Jose",
  St_Johns: "St Johns Saint Johns",
  Jakarta: "Java",
};
// zone.tab reference cities, in arcseconds. These are never user coordinates.
function coordinates(value) {
  const pair =
    /^([+-])(\d{2})(\d{2})(\d{2})?([+-])(\d{3})(\d{2})(\d{2})?$/.exec(value);
  if (!pair) throw Error("Check zone.tab coordinates");
  const seconds = (i) =>
    (pair[i] === "-" ? -1 : 1) *
    (+pair[i + 1] * 3600 + +pair[i + 2] * 60 + +(pair[i + 3] || 0));
  return [seconds(1), seconds(5)];
}
const result = places.map(([cc, point, id, comment = ""]) => {
  const name = id.split("/").at(-1);
  const city = location[name] || name.replaceAll("_", " ");
  const label = [city, states[name] === city ? "" : states[name], countries[cc]]
    .filter(Boolean)
    .join(", ");
  const [region, abbr] = regions[name] || [];
  const more = [cc, keywords[cc], abbr, near[name]].filter(Boolean).join(" ");
  return [
    id,
    label,
    region || "",
    more,
    (links.get(id) || []).join(" "),
    ...coordinates(point),
    comment.includes("most areas") ? "1" : "0",
  ];
});
result.push([
  "UTC",
  "UTC",
  "Coordinated Universal Time",
  "GMT Greenwich Mean Time",
  "Etc/UTC Etc/GMT GMT Zulu",
  "",
  "",
  "0",
]);
const key = (s) => s.normalize("NFD").replace(/\p{M}/gu, "").toLowerCase();
result.sort((a, b) =>
  key(a[1]) < key(b[1]) ? -1 : key(a[1]) > key(b[1]) ? 1 : 0,
);
const table = result.map((r) => r.join("|")).join("\n");
if (
  /[\x60$\\]/.test(table) ||
  new Set(result.map((r) => r[0])).size !== result.length
)
  throw Error("Review place table");
writeFileSync("app/src/main/res/raw/orbital_zones.txt", table + "\n");
writeFileSync(
  join(web, "zone-data.mjs"),
  "// Generated by Orbital tools/zones.mjs from public-domain tzdb.\nexport default " +
    String.fromCharCode(96) +
    table +
    String.fromCharCode(96) +
    ";\n",
);
