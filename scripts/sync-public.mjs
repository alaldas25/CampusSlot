import fs from "node:fs";
import path from "node:path";

const root = process.cwd();
const srcWeb = path.join(root, "src", "web");
const srcImages = path.join(root, "Images");
const srcRoot = path.join(root, "src");

const outPublic = path.join(root, "public");
const outPublicImages = path.join(outPublic, "images");
const outApiData = path.join(root, "api", "_data");

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

function copyFile(from, to) {
  ensureDir(path.dirname(to));
  fs.copyFileSync(from, to);
}

ensureDir(outPublic);
ensureDir(outPublicImages);
ensureDir(outApiData);

for (const file of ["index.html", "styles.css", "app.js"]) {
  copyFile(path.join(srcWeb, file), path.join(outPublic, file));
}

if (fs.existsSync(srcImages)) {
  for (const entry of fs.readdirSync(srcImages)) {
    const full = path.join(srcImages, entry);
    if (fs.statSync(full).isFile() && /\.(png|jpe?g|webp|svg|ico)$/i.test(entry)) {
      copyFile(full, path.join(outPublicImages, entry));
    }
  }
}

for (const csv of ["AP_Project.csv", "Post_Conditions.csv"]) {
  const from = path.join(srcRoot, csv);
  if (fs.existsSync(from)) {
    copyFile(from, path.join(outApiData, csv));
  }
}

console.log("Synced src/web -> public/, Images -> public/images/, CSVs -> api/_data/");
